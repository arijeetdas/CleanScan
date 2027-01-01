//! CleanScan Document Super-Resolution Kernel
//!
//! Zero-dependency, OOM-safe native Rust super-resolution tailored for mixed
//! text + diagram + tinted-card + gradient/photo screenshot & scan PDFs:
//! 1. Pre-upscale gentle 3x3 edge-preserving bilateral de-ringing (smooths gradient banding
//!    and JPEG mosquito noise without eroding 1px text serifs)
//! 2. Scharr 2x2 structure-tensor Edge-Directed (range-gated tangent smoothing) +
//!    Anti-Ringing Catmull-Rom 4x4 Bicubic upscaling (erases diagonal text/arrow stair-stepping)
//! 3. 13-tap-diamond Two-Color Sub-Pixel Anti-Aliased Contour Reconstruction (`p_min` <-> `p_max`):
//!    - Reconstructs crisp vector-like edges for ANY text/background color pair (black on white,
//!      black on pale cream/blue cards, white on dark-blue covers, colored headings/links, colored
//!      diagram borders) with ZERO white halos and ZERO color fringing
//!    - Preserves smooth gradients untouched (`contrast < 18`) and enhances photographic/diagram
//!      regions via chroma-safe CAS + gentle vibrance

#[inline(always)]
fn luma_u8(px: u32) -> u8 {
    let r = (px >> 16) & 0xFF;
    let g = (px >> 8) & 0xFF;
    let b = px & 0xFF;
    ((77 * r + 150 * g + 29 * b) >> 8) as u8
}

#[inline(always)]
fn clamp_i32(v: i32, lo: i32, hi: i32) -> i32 {
    if v < lo {
        lo
    } else if v > hi {
        hi
    } else {
        v
    }
}

#[inline(always)]
fn clamp_f32(v: f32, lo: f32, hi: f32) -> f32 {
    if v < lo {
        lo
    } else if v > hi {
        hi
    } else {
        v
    }
}

#[inline(always)]
fn catmull_rom_weights(t: f32) -> [f32; 4] {
    let t2 = t * t;
    let t3 = t2 * t;
    [
        -0.5 * t + t2 - 0.5 * t3,
        1.0 - 2.5 * t2 + 1.5 * t3,
        0.5 * t + 2.0 * t2 - 1.5 * t3,
        -0.5 * t2 + 0.5 * t3,
    ]
}

#[inline(always)]
fn sample_bilinear_rgb(src: &[u32], w: usize, h: usize, fx: f32, fy: f32) -> (f32, f32, f32) {
    let max_x = (w - 1) as f32;
    let max_y = (h - 1) as f32;
    let x = clamp_f32(fx, 0.0, max_x);
    let y = clamp_f32(fy, 0.0, max_y);
    let x0 = x as usize;
    let y0 = y as usize;
    let x1 = (x0 + 1).min(w - 1);
    let y1 = (y0 + 1).min(h - 1);
    let tx = x - x0 as f32;
    let ty = y - y0 as f32;

    let p00 = src[y0 * w + x0];
    let p10 = src[y0 * w + x1];
    let p01 = src[y1 * w + x0];
    let p11 = src[y1 * w + x1];

    let w00 = (1.0 - tx) * (1.0 - ty);
    let w10 = tx * (1.0 - ty);
    let w01 = (1.0 - tx) * ty;
    let w11 = tx * ty;

    let r = ((p00 >> 16) & 0xFF) as f32 * w00
        + ((p10 >> 16) & 0xFF) as f32 * w10
        + ((p01 >> 16) & 0xFF) as f32 * w01
        + ((p11 >> 16) & 0xFF) as f32 * w11;
    let g = ((p00 >> 8) & 0xFF) as f32 * w00
        + ((p10 >> 8) & 0xFF) as f32 * w10
        + ((p01 >> 8) & 0xFF) as f32 * w01
        + ((p11 >> 8) & 0xFF) as f32 * w11;
    let b = (p00 & 0xFF) as f32 * w00
        + (p10 & 0xFF) as f32 * w10
        + (p01 & 0xFF) as f32 * w01
        + (p11 & 0xFF) as f32 * w11;
    (r, g, b)
}

#[inline(always)]
fn smoothstep(edge0: f32, edge1: f32, x: f32) -> f32 {
    let t = clamp_f32((x - edge0) / (edge1 - edge0), 0.0, 1.0);
    t * t * (3.0 - 2.0 * t)
}

/// Pass 1: Gentle 3x3 edge-preserving bilateral de-ringing on source image.
/// Suppresses faint JPEG mosquito noise around text and smooths subtle cover gradient banding
/// without eroding thin 1px text serifs or crossbars.
fn denoise_source_gentle(src: &[u32], w: usize, h: usize) -> Vec<u32> {
    if w < 3 || h < 3 {
        return src.to_vec();
    }
    let mut out = src.to_vec();
    let mut luma = vec![0u8; w * h];
    for (i, &px) in src.iter().enumerate() {
        luma[i] = luma_u8(px);
    }

    for y in 1..(h - 1) {
        let row = y * w;
        for x in 1..(w - 1) {
            let idx = row + x;
            let p_center = src[idx];
            let cr = ((p_center >> 16) & 0xFF) as i32;
            let cg = ((p_center >> 8) & 0xFF) as i32;
            let cb = (p_center & 0xFF) as i32;
            let chroma = cr.max(cg).max(cb) - cr.min(cg).min(cb);
            // Never flatten smooth colored gradients (preserves natural cover gradient dithering!)
            if chroma > 16 {
                continue;
            }
            let cy = luma[idx] as i32;
            let mut sum_w = 5i32;
            let mut sr = cr * 5;
            let mut sg = cg * 5;
            let mut sb = cb * 5;

            let offsets: [(isize, isize, i32); 8] = [
                (-1, 0, 2),
                (1, 0, 2),
                (0, -1, 2),
                (0, 1, 2),
                (-1, -1, 1),
                (1, -1, 1),
                (-1, 1, 1),
                (1, 1, 1),
            ];

            for &(ox, oy, sw) in &offsets {
                let nidx = ((y as isize + oy) as usize) * w + ((x as isize + ox) as usize);
                let diff = (luma[nidx] as i32 - cy).abs();
                if diff <= 10 {
                    let weight = sw * (12 - diff);
                    let np = src[nidx];
                    sr += (((np >> 16) & 0xFF) as i32) * weight;
                    sg += (((np >> 8) & 0xFF) as i32) * weight;
                    sb += ((np & 0xFF) as i32) * weight;
                    sum_w += weight;
                }
            }

            let half = sum_w / 2;
            let r = ((sr + half) / sum_w).clamp(0, 255) as u32;
            let g = ((sg + half) / sum_w).clamp(0, 255) as u32;
            let b = ((sb + half) / sum_w).clamp(0, 255) as u32;
            out[idx] = 0xFF00_0000 | (r << 16) | (g << 8) | b;
        }
    }
    out
}

/// Precomputes Scharr 2x2 structure tensor edge tangent `(tx, ty)` and coherence `coh` per source pixel.
fn compute_edge_field(src: &[u32], w: usize, h: usize) -> Vec<(f32, f32, f32)> {
    let n = w * h;
    let mut luma = vec![0.0f32; n];
    for (i, &px) in src.iter().enumerate() {
        luma[i] = luma_u8(px) as f32;
    }

    let mut jxx = vec![0.0f32; n];
    let mut jyy = vec![0.0f32; n];
    let mut jxy = vec![0.0f32; n];

    for y in 1..(h.saturating_sub(1)) {
        let row = y * w;
        let up = row - w;
        let dn = row + w;
        for x in 1..(w.saturating_sub(1)) {
            let gx = (3.0 * luma[up + x + 1] + 10.0 * luma[row + x + 1] + 3.0 * luma[dn + x + 1])
                - (3.0 * luma[up + x - 1] + 10.0 * luma[row + x - 1] + 3.0 * luma[dn + x - 1]);
            let gy = (3.0 * luma[dn + x - 1] + 10.0 * luma[dn + x] + 3.0 * luma[dn + x + 1])
                - (3.0 * luma[up + x - 1] + 10.0 * luma[up + x] + 3.0 * luma[up + x + 1]);
            let gx = gx * (1.0 / 32.0);
            let gy = gy * (1.0 / 32.0);
            let idx = row + x;
            jxx[idx] = gx * gx;
            jyy[idx] = gy * gy;
            jxy[idx] = gx * gy;
        }
    }

    let mut field = vec![(0.0f32, 0.0f32, 0.0f32); n];
    for y in 1..(h.saturating_sub(1)) {
        let row = y * w;
        let up = row - w;
        let dn = row + w;
        for x in 1..(w.saturating_sub(1)) {
            let idx = row + x;
            let sxx = jxx[up + x - 1]
                + jxx[up + x]
                + jxx[up + x + 1]
                + jxx[row + x - 1]
                + 2.0 * jxx[idx]
                + jxx[row + x + 1]
                + jxx[dn + x - 1]
                + jxx[dn + x]
                + jxx[dn + x + 1];
            let syy = jyy[up + x - 1]
                + jyy[up + x]
                + jyy[up + x + 1]
                + jyy[row + x - 1]
                + 2.0 * jyy[idx]
                + jyy[row + x + 1]
                + jyy[dn + x - 1]
                + jyy[dn + x]
                + jyy[dn + x + 1];
            let sxy = jxy[up + x - 1]
                + jxy[up + x]
                + jxy[up + x + 1]
                + jxy[row + x - 1]
                + 2.0 * jxy[idx]
                + jxy[row + x + 1]
                + jxy[dn + x - 1]
                + jxy[dn + x]
                + jxy[dn + x + 1];

            let trace = sxx + syy;
            if trace < 240.0 {
                continue;
            }
            let diff = sxx - syy;
            let disc = (diff * diff + 4.0 * sxy * sxy).sqrt();
            let lam1 = 0.5 * (trace + disc);
            let lam2 = 0.5 * (trace - disc);
            let coh = ((lam1 - lam2) / (lam1 + lam2 + 1e-4)).clamp(0.0, 1.0);
            if coh < 0.30 {
                continue;
            }
            let angle = 0.5 * (2.0 * sxy).atan2(diff);
            let nx = angle.cos();
            let ny = angle.sin();
            field[idx] = (-ny, nx, coh);
        }
    }
    field
}

/// Full 3-pass Document Super-Resolution kernel (ARGB8888 -> ARGB8888).
///
/// `strength` in `0.5..1.5` controls text contour reconstruction & sharpening intensity
/// (recommended: `1.0` for balanced crisp print quality).
pub fn upscale_document_argb(
    src: &[u32],
    src_w: usize,
    src_h: usize,
    dst: &mut [u32],
    dst_w: usize,
    dst_h: usize,
    strength: f32,
) {
    if src_w < 2 || src_h < 2 || dst_w < 2 || dst_h < 2 {
        return;
    }
    if src.len() < src_w * src_h || dst.len() < dst_w * dst_h {
        return;
    }

    let strength = clamp_f32(strength, 0.4, 1.5);

    // Pass 1: Gentle edge-preserving pre-upscale de-ringing
    let clean_src = denoise_source_gentle(src, src_w, src_h);

    // Precompute Scharr 2x2 structure tensor for edge-directed contour interpolation
    let edge_field = compute_edge_field(&clean_src, src_w, src_h);

    // Pass 2: Structure-Tensor Edge-Directed + Anti-Ringing Catmull-Rom Bicubic Upscaling
    let scale_x = src_w as f32 / dst_w as f32;
    let scale_y = src_h as f32 / dst_h as f32;
    let max_sx = (src_w - 1) as i32;
    let max_sy = (src_h - 1) as i32;

    for dy in 0..dst_h {
        let fy = (dy as f32 + 0.5) * scale_y - 0.5;
        let iy = fy.floor() as i32;
        let ty = fy - iy as f32;
        let wy = catmull_rom_weights(ty);
        let ys = [
            clamp_i32(iy - 1, 0, max_sy) as usize,
            clamp_i32(iy, 0, max_sy) as usize,
            clamp_i32(iy + 1, 0, max_sy) as usize,
            clamp_i32(iy + 2, 0, max_sy) as usize,
        ];
        let sy_near = clamp_i32(fy.round() as i32, 0, max_sy) as usize;
        let edge_row = sy_near * src_w;
        let out_row = dy * dst_w;

        for dx in 0..dst_w {
            let fx = (dx as f32 + 0.5) * scale_x - 0.5;
            let ix = fx.floor() as i32;
            let tx = fx - ix as f32;
            let wx = catmull_rom_weights(tx);
            let xs = [
                clamp_i32(ix - 1, 0, max_sx) as usize,
                clamp_i32(ix, 0, max_sx) as usize,
                clamp_i32(ix + 1, 0, max_sx) as usize,
                clamp_i32(ix + 2, 0, max_sx) as usize,
            ];

            // 4x4 Catmull-Rom bicubic interpolation
            let mut r_bic = 0.0f32;
            let mut g_bic = 0.0f32;
            let mut b_bic = 0.0f32;

            for ky in 0..4 {
                let row = ys[ky] * src_w;
                let w_y = wy[ky];
                let mut rr = 0.0f32;
                let mut gg = 0.0f32;
                let mut bb = 0.0f32;
                for kx in 0..4 {
                    let p = clean_src[row + xs[kx]];
                    let w_x = wx[kx];
                    rr += ((p >> 16) & 0xFF) as f32 * w_x;
                    gg += ((p >> 8) & 0xFF) as f32 * w_x;
                    bb += (p & 0xFF) as f32 * w_x;
                }
                r_bic += rr * w_y;
                g_bic += gg * w_y;
                b_bic += bb * w_y;
            }

            // Anti-ringing 2x2 neighborhood clamp (prevents Catmull-Rom Gibb's halos around text!)
            let p00 = clean_src[ys[1] * src_w + xs[1]];
            let p10 = clean_src[ys[1] * src_w + xs[2]];
            let p01 = clean_src[ys[2] * src_w + xs[1]];
            let p11 = clean_src[ys[2] * src_w + xs[2]];

            let r_min = (((p00 >> 16) & 0xFF)
                .min((p10 >> 16) & 0xFF)
                .min((p01 >> 16) & 0xFF)
                .min((p11 >> 16) & 0xFF)) as f32;
            let r_max = (((p00 >> 16) & 0xFF)
                .max((p10 >> 16) & 0xFF)
                .max((p01 >> 16) & 0xFF)
                .max((p11 >> 16) & 0xFF)) as f32;
            let g_min = (((p00 >> 8) & 0xFF)
                .min((p10 >> 8) & 0xFF)
                .min((p01 >> 8) & 0xFF)
                .min((p11 >> 8) & 0xFF)) as f32;
            let g_max = (((p00 >> 8) & 0xFF)
                .max((p10 >> 8) & 0xFF)
                .max((p01 >> 8) & 0xFF)
                .max((p11 >> 8) & 0xFF)) as f32;
            let b_min = ((p00 & 0xFF)
                .min(p10 & 0xFF)
                .min(p01 & 0xFF)
                .min(p11 & 0xFF)) as f32;
            let b_max = ((p00 & 0xFF)
                .max(p10 & 0xFF)
                .max(p01 & 0xFF)
                .max(p11 & 0xFF)) as f32;

            let mut r = clamp_f32(r_bic, (r_min - 4.0).max(0.0), (r_max + 4.0).min(255.0));
            let mut g = clamp_f32(g_bic, (g_min - 4.0).max(0.0), (g_max + 4.0).min(255.0));
            let mut b = clamp_f32(b_bic, (b_min - 4.0).max(0.0), (b_max + 4.0).min(255.0));

            // Range-gated directional tangent smoothing along coherent curves/diagonals.
            // Eliminates 45-degree stair-stepping on letters & arrows without bridging small counters.
            let sx_near = clamp_i32(fx.round() as i32, 0, max_sx) as usize;
            let (etx, ety, coh) = edge_field[edge_row + sx_near];
            if coh > 0.35 {
                let yc = 0.299 * r + 0.587 * g + 0.114 * b;
                let (rm, gm, bm) =
                    sample_bilinear_rgb(&clean_src, src_w, src_h, fx - etx * 0.58, fy - ety * 0.58);
                let (rp, gp, bp) =
                    sample_bilinear_rgb(&clean_src, src_w, src_h, fx + etx * 0.58, fy + ety * 0.58);
                let ym = 0.299 * rm + 0.587 * gm + 0.114 * bm;
                let yp = 0.299 * rp + 0.587 * gp + 0.114 * bp;

                let wm = if (ym - yc).abs() < 48.0 { 0.26 } else { 0.0 };
                let wp = if (yp - yc).abs() < 48.0 { 0.26 } else { 0.0 };
                let wsum = wm + wp;
                if wsum > 0.0 {
                    let wc = 1.0 - wsum;
                    let r_dir = wc * r + wm * rm + wp * rp;
                    let g_dir = wc * g + wm * gm + wp * gp;
                    let b_dir = wc * b + wm * bm + wp * bp;
                    let blend = clamp_f32((coh - 0.35) / 0.65, 0.0, 1.0) * 0.72;
                    r = r * (1.0 - blend) + r_dir * blend;
                    g = g * (1.0 - blend) + g_dir * blend;
                    b = b * (1.0 - blend) + b_dir * blend;
                }
            }

            // 2x2 Bayer sub-LSB ordered dithering on subtle smooth gradients (range 1..12):
            // eliminates 8-bit contour banding on dark covers while keeping solid paper exact!
            let max_span = (r_max - r_min).max(g_max - g_min).max(b_max - b_min);
            let dither = if max_span > 0.5 && max_span <= 14.0 {
                const BAYER2X2: [f32; 4] = [-0.375, 0.125, 0.375, -0.125];
                BAYER2X2[((dy & 1) << 1) | (dx & 1)]
            } else {
                0.0
            };

            dst[out_row + dx] = 0xFF00_0000
                | ((clamp_f32((r + dither).round(), 0.0, 255.0) as u32) << 16)
                | ((clamp_f32((g + dither).round(), 0.0, 255.0) as u32) << 8)
                | (clamp_f32((b + dither).round(), 0.0, 255.0) as u32);
        }
    }

    // Pass 3: 13-tap-diamond Two-Color Sub-Pixel Contour Reconstruction + Global Tone Uniformity
    reconstruct_contours_and_enhance_color(dst, dst_w, dst_h, strength);
}

#[inline(always)]
fn refine_neutral_tone(r: i32, g: i32, b: i32) -> (i32, i32, i32) {
    let max_rgb = r.max(g).max(b);
    let min_rgb = r.min(g).min(b);
    let chroma = max_rgb - min_rgb;
    if chroma > 18 {
        return (r, g, b);
    }
    let y = (77 * r + 150 * g + 29 * b) >> 8;

    // 1. Uniform smooth ink deepening for neutral dark text (consistent on edges AND bold stroke interiors!)
    if y < 80 {
        let chroma_w = (18 - chroma) as f32 / 18.0;
        let dark_w = (80 - y) as f32 / 80.0;
        let factor = 1.0 - 0.24 * chroma_w * dark_w;
        return (
            clamp_i32((r as f32 * factor).round() as i32, 0, 255),
            clamp_i32((g as f32 * factor).round() as i32, 0, 255),
            clamp_i32((b as f32 * factor).round() as i32, 0, 255),
        );
    }

    // 2. Strictly neutral paper haze cleanup (chroma <= 10 keeps pale cream/blue cards 100% intact!)
    if chroma <= 10 && y >= 244 {
        let chroma_w = (10 - chroma) as f32 / 10.0;
        let lift = (((255 - y) as f32) * 0.72 * chroma_w).round() as i32;
        return (
            (r + lift).min(255),
            (g + lift).min(255),
            (b + lift).min(255),
        );
    }

    (r, g, b)
}

fn reconstruct_contours_and_enhance_color(buf: &mut [u32], w: usize, h: usize, strength: f32) {
    if w < 5 || h < 5 {
        return;
    }
    let n = w * h;
    // Snapshot Pass-2 output so all reads see consistent neighborhood colors
    let src = buf.to_vec();
    let mut luma = vec![0u8; n];
    for i in 0..n {
        luma[i] = luma_u8(src[i]);
    }

    // Steepening window: compresses blurry 3-4px upscaled ramps into crisp 1.2-1.5px FreeType AA
    let edge_lo = clamp_f32(0.16 + 0.08 * strength, 0.18, 0.30);
    let edge_hi = 1.0 - edge_lo;
    let contour_blend = clamp_f32(0.70 + 0.22 * strength, 0.65, 0.94);
    let cas_gain = clamp_f32(0.95 * strength, 0.55, 1.35);

    // 13-tap diamond offsets: full 3x3 + cardinal +/-2 (spans 5px ramp width, 2x faster than 5x5!)
    let w_isize = w as isize;
    let diamond: [isize; 13] = [
        -2 * w_isize,
        -w_isize - 1,
        -w_isize,
        -w_isize + 1,
        -2,
        -1,
        0,
        1,
        2,
        w_isize - 1,
        w_isize,
        w_isize + 1,
        2 * w_isize,
    ];

    for y in 2..(h - 2) {
        let row = y * w;
        let up = row - w;
        let dn = row + w;
        for x in 2..(w - 2) {
            let idx = row + x;
            let cur_px = src[idx];
            let cur_y = luma[idx] as i32;
            let r = ((cur_px >> 16) & 0xFF) as i32;
            let g = ((cur_px >> 8) & 0xFF) as i32;
            let b = (cur_px & 0xFF) as i32;

            // Find local darkest & brightest anchor pixels across 13-tap diamond
            let mut min_y = cur_y;
            let mut max_y = cur_y;
            let mut min_px = cur_px;
            let mut max_px = cur_px;

            for &off in &diamond {
                let nidx = (idx as isize + off) as usize;
                let vy = luma[nidx] as i32;
                if vy < min_y {
                    min_y = vy;
                    min_px = src[nidx];
                } else if vy > max_y {
                    max_y = vy;
                    max_px = src[nidx];
                }
            }

            let contrast = max_y - min_y;

            // Smooth gradients & solid interiors (e.g., Page 1 blue cover, bold letter cores, paper)
            if contrast < 16 {
                let (nr, ng, nb) = refine_neutral_tone(r, g, b);
                if nr != r || ng != g || nb != b {
                    buf[idx] = 0xFF00_0000
                        | ((nr as u32) << 16)
                        | ((ng as u32) << 8)
                        | (nb as u32);
                }
                continue;
            }

            // Compute normalized position t along local two-tone segment p_min -> p_max
            let t = (cur_y - min_y) as f32 / (contrast as f32);
            let r_lo = ((min_px >> 16) & 0xFF) as f32;
            let g_lo = ((min_px >> 8) & 0xFF) as f32;
            let b_lo = (min_px & 0xFF) as f32;
            let r_hi = ((max_px >> 16) & 0xFF) as f32;
            let g_hi = ((max_px >> 8) & 0xFF) as f32;
            let b_hi = (max_px & 0xFF) as f32;

            // Check how closely the current pixel lies on the two-tone line (text/diagram vs complex photo)
            let pred_r = r_lo + t * (r_hi - r_lo);
            let pred_g = g_lo + t * (g_hi - g_lo);
            let pred_b = b_lo + t * (b_hi - b_lo);
            let col_err =
                (r as f32 - pred_r).abs() + (g as f32 - pred_g).abs() + (b as f32 - pred_b).abs();

            // Smooth transition from pure gradients (contrast=16) to crisp text/borders (contrast>=48)
            let contrast_w = clamp_f32((contrast - 16) as f32 / 32.0, 0.0, 1.0);
            let two_tone_w = clamp_f32((42.0 - col_err) / 24.0, 0.0, 1.0) * contrast_w;

            let (mut nr, mut ng, mut nb) = if two_tone_w > 0.15 {
                // FreeType-style sub-pixel anti-aliased contour reconstruction in full RGB!
                // Works identically for black-on-white, black-on-cream/blue cards, white-on-navy
                // covers, colored headings, hyperlinks, and crisp rounded diagram borders!
                let s = smoothstep(edge_lo, edge_hi, t);
                let recon_r = r_lo + s * (r_hi - r_lo);
                let recon_g = g_lo + s * (g_hi - g_lo);
                let recon_b = b_lo + s * (b_hi - b_lo);
                let w_mix = contour_blend * two_tone_w;
                (
                    clamp_i32((r as f32 * (1.0 - w_mix) + recon_r * w_mix).round() as i32, 0, 255),
                    clamp_i32((g as f32 * (1.0 - w_mix) + recon_g * w_mix).round() as i32, 0, 255),
                    clamp_i32((b as f32 * (1.0 - w_mix) + recon_b * w_mix).round() as i32, 0, 255),
                )
            } else {
                // Complex photographic/multi-color region: chroma-safe 3x3 CAS + gentle vibrance (+7%)
                let blur_sum = (luma[up + x - 1] as u32
                    + luma[up + x + 1] as u32
                    + luma[dn + x - 1] as u32
                    + luma[dn + x + 1] as u32)
                    + ((luma[up + x] as u32
                        + luma[dn + x] as u32
                        + luma[idx - 1] as u32
                        + luma[idx + 1] as u32)
                        << 1)
                    + ((cur_y as u32) << 2);
                let blur_y = ((blur_sum + 8) >> 4) as i32;
                let detail = cur_y - blur_y;
                let sharp_y = clamp_i32(
                    cur_y + ((detail as f32) * cas_gain).round() as i32,
                    (min_y - 10).max(0),
                    (max_y + 10).min(255),
                );
                let dy = sharp_y - cur_y;
                let mut rr = r + dy;
                let mut gg = g + dy;
                let mut bb = b + dy;
                let chroma = r.max(g).max(b) - r.min(g).min(b);
                if chroma >= 28 && chroma <= 215 {
                    let avg = (rr + gg + bb) / 3;
                    rr = avg + ((rr - avg) * 107) / 100;
                    gg = avg + ((gg - avg) * 107) / 100;
                    bb = avg + ((bb - avg) * 107) / 100;
                }
                (
                    clamp_i32(rr, 0, 255),
                    clamp_i32(gg, 0, 255),
                    clamp_i32(bb, 0, 255),
                )
            };

            // Apply consistent neutral ink deepening & neutral paper cleanup so edges and bold interiors match
            let (fr, fg, fb) = refine_neutral_tone(nr, ng, nb);
            nr = fr;
            ng = fg;
            nb = fb;

            buf[idx] = 0xFF00_0000
                | ((nr as u32) << 16)
                | ((ng as u32) << 8)
                | (nb as u32);
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::Instant;

    #[test]
    fn test_upscale_reconstructs_crisp_text_edge_and_pure_white_paper() {
        // Simulate a 32x32 blurry screenshot text stroke on slightly muddy grey paper (246)
        let sw = 32usize;
        let sh = 32usize;
        let mut src = vec![0xFFF6_F6F6u32; sw * sh];
        for y in 10..22 {
            for x in 12..18 {
                let val: u32 = if x == 12 || x == 17 { 145 } else { 40 };
                src[y * sw + x] = 0xFF00_0000 | (val << 16) | (val << 8) | val;
            }
        }
        let dw = 64usize;
        let dh = 64usize;
        let mut dst = vec![0u32; dw * dh];
        upscale_document_argb(&src, sw, sh, &mut dst, dw, dh, 1.0);

        // Bold ink interior should be uniformly deepened below 40 (no lighter hollow center!)
        let core_luma = luma_u8(dst[32 * dw + 30]);
        assert!(core_luma <= 36, "Expected crisp dark ink core, got {core_luma}");

        // Paper background near text should be lifted cleanly toward pure white (255)
        let paper_luma = luma_u8(dst[32 * dw + 20]);
        assert!(paper_luma >= 250, "Expected clean white paper, got {paper_luma}");
    }

    #[test]
    fn test_upscale_preserves_tinted_card_background_without_white_halo() {
        // Simulate black text inside a pale blue card header (#EAF1FA -> R=234, G=241, B=250)
        let sw = 32usize;
        let sh = 32usize;
        let card_bg = 0xFFEA_F1FAu32;
        let mut src = vec![card_bg; sw * sh];
        for y in 10..22 {
            for x in 14..18 {
                src[y * sw + x] = 0xFF20_2020u32;
            }
        }
        let dw = 64usize;
        let dh = 64usize;
        let mut dst = vec![0u32; dw * dh];
        upscale_document_argb(&src, sw, sh, &mut dst, dw, dh, 1.0);

        // Pixel right next to the letter must stay pale blue (B - R >= 12), NOT bleached white!
        let beside = dst[32 * dw + 24];
        let r = ((beside >> 16) & 0xFF) as i32;
        let b = (beside & 0xFF) as i32;
        assert!(b - r >= 12, "Expected pale blue card tint preserved without halo, got R={r} B={b}");
    }

    #[test]
    fn test_upscale_preserves_smooth_dark_blue_gradient_without_banding() {
        let sw = 48usize;
        let sh = 48usize;
        let mut src = vec![0u32; sw * sh];
        for y in 0..sh {
            for x in 0..sw {
                let r = (18 + (x + y) / 4).min(60) as u32;
                let g = (38 + (x + y) / 2).min(110) as u32;
                let b = (88 + (x + y)).min(210) as u32;
                src[y * sw + x] = 0xFF00_0000 | (r << 16) | (g << 8) | b;
            }
        }
        let dw = 96usize;
        let dh = 96usize;
        let mut dst = vec![0u32; dw * dh];
        upscale_document_argb(&src, sw, sh, &mut dst, dw, dh, 1.0);

        for y in 4..(dh - 4) {
            for x in 4..(dw - 4) {
                let a = luma_u8(dst[y * dw + x]) as i32;
                let b = luma_u8(dst[y * dw + x + 1]) as i32;
                assert!((a - b).abs() <= 6, "Gradient jump too high at ({x},{y}): {a} vs {b}");
            }
        }
    }

    #[test]
    fn benchmark_reference_page_upscale_1146x1684_to_2292x3368() {
        let sw = 1146usize;
        let sh = 1684usize;
        let src = vec![0xFFF8_F8F8u32; sw * sh];
        let dw = 2292usize;
        let dh = 3368usize;
        let mut dst = vec![0u32; dw * dh];
        let t0 = Instant::now();
        upscale_document_argb(&src, sw, sh, &mut dst, dw, dh, 1.0);
        println!("BENCH_RUST_SR_1146x1684_TO_2292x3368_MS={}", t0.elapsed().as_millis());
    }
}
