---
name: Midnight Slate
colors:
  surface: '#0f1419'
  surface-dim: '#0f1419'
  surface-bright: '#353a40'
  surface-container-lowest: '#0a0f14'
  surface-container-low: '#171c22'
  surface-container: '#1b2026'
  surface-container-high: '#252a31'
  surface-container-highest: '#30353b'
  on-surface: '#dee3eb'
  on-surface-variant: '#c2c7cb'
  inverse-surface: '#dee3eb'
  inverse-on-surface: '#2c3137'
  outline: '#8c9195'
  outline-variant: '#42484b'
  surface-tint: '#aecbda'
  primary: '#aecbda'
  on-primary: '#183440'
  primary-container: '#8da9b8'
  on-primary-container: '#233e4b'
  inverse-primary: '#476270'
  secondary: '#b8cace'
  on-secondary: '#233336'
  secondary-container: '#3c4c4f'
  on-secondary-container: '#aabbbf'
  tertiary: '#eabe9f'
  on-tertiary: '#452a15'
  tertiary-container: '#c69d80'
  on-tertiary-container: '#51351e'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#cae7f7'
  primary-fixed-dim: '#aecbda'
  on-primary-fixed: '#001f2a'
  on-primary-fixed-variant: '#2f4a57'
  secondary-fixed: '#d4e6ea'
  secondary-fixed-dim: '#b8cace'
  on-secondary-fixed: '#0e1e21'
  on-secondary-fixed-variant: '#3a494d'
  tertiary-fixed: '#ffdcc4'
  tertiary-fixed-dim: '#eabe9f'
  on-tertiary-fixed: '#2d1604'
  on-tertiary-fixed-variant: '#5e4029'
  background: '#0f1419'
  on-background: '#dee3eb'
  surface-variant: '#30353b'
typography:
  headline-xl:
    fontFamily: Plus Jakarta Sans
    fontSize: 36px
    fontWeight: '600'
    lineHeight: 44px
    letterSpacing: -0.02em
  headline-xl-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 34px
    letterSpacing: -0.015em
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 20px
    fontWeight: '500'
    lineHeight: 28px
  title-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '500'
    lineHeight: 24px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-md:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 18px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.04em
rounded:
  sm: 0.5rem
  DEFAULT: 1rem
  md: 1.5rem
  lg: 2rem
  xl: 3rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-tablet: 1.5rem
  gutter-desktop: 2rem
  margin: 1.25rem
  margin-tablet: 2rem
  margin-desktop: 3rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
  space-2xl: 3rem
---

## Brand & Style

The design system embodies a calm, late-night acoustic sanctuary. Built for audiophiles and thoughtful listeners, it prioritizes acoustic immersion over visual noise. The atmosphere is quiet, monolithic, and deeply refined, drawing inspiration from modern matte acoustic hardware and architectural slate surfaces.

Key brand attributes:
- **Atmospheric & Subdued:** Strictly devoid of harsh contrasts, saturated neons, or jarring bright accents. The UI recedes effortlessly, allowing album art and sound architecture to lead.
- **Architectural Tactility:** Subtle shifts in cool slate tonalities provide structure without relying on rigid dividers or loud drop shadows.
- **Continuous Fluidity:** Designed natively for Android's tactile gestures, featuring docked media surfaces, seamless sheet transitions, and precision scrubber physics.

## Colors

The palette operates entirely within a carefully calibrated low-stimulus dark spectrum. No pure `#000000` or stark `#FFFFFF` is permitted, eliminating optical glare during low-light listening sessions.

- **Main Canvas (`#20252B`):** The foundational substrate of the application.
- **Card Surface (`#292F36`):** Base container for content groups, playlist cards, and horizontal carousel items.
- **Elevated Surface (`#323A42`):** Floating controls, modal bottom sheets, contextual popovers, and the docked persistent mini player.
- **Primary Accent (`#8DA9B8`):** Soft blue-gray dedicated to active playback states, progress fills, and selected navigation destinations.
- **Secondary Accent (`#A4B5B9`):** Muted slate cyan applied to secondary metadata badges, active toggle tracks, and contextual accents.
- **Structural Lines (`#3A4249`):** Low-contrast dividers and borders used sparingly to preserve edge clarity.
- **Primary Typography (`#E2E5E5`):** Soft silver for song titles, headers, and high-priority labels.
- **Secondary Typography (`#A0AAAF`):** Muted cool gray for artist credits, durations, timestamps, and inactive iconography.

## Typography

The typographic hierarchy pairs the contemporary geometric rhythm of Plus Jakarta Sans for displays with the precise legibility of Inter for continuous data, lists, and playback metadata.

- **Header Treatment:** Headlines employ tight negative tracking to maintain visual cohesion against dark slate surfaces.
- **Metadata Hierarchy:** Track durations, timestamps, and audio bitrates utilize tabular figures (`tnum`) in Inter to guarantee alignment across vertically scrolling lists and real-time scrubbers.
- **Contrast Ratio:** All body and label copy pairings guarantee compliance with accessible dark-mode reading standards against both the main canvas (`#20252B`) and card surfaces (`#292F36`).

## Layout & Spacing

The layout utilizes a dynamic fluid column architecture bound by safe paddings and strict Android system bar insets.

- **Grid Dynamics:** Handheld devices use a 4-column layout with `16px` (`1rem`) gutters and `20px` (`1.25rem`) screen margins. Tablet and landscape modes scale to an 8-column layout with `24px` (`1.5rem`) gutters, allowing side-by-side queue and album presentation.
- **Horizontal Carousels:** Content carousels break canvas margins symmetrically, extending edge-to-edge with `20px` leading padding to encourage horizontal gesture discovery without hard visual boundaries.
- **Vertical Rhythm:** Components stack on a rigorous `4px` / `8px` baseline. Primary module groupings are partitioned by `24px` (`space-lg`) to `32px` (`space-xl`), eliminating the need for solid divider lines between full sections.
- **System Dock Insets:** Layout calculations reserve a persistent baseline offset equal to the Android navigation bar + bottom navigation bar (`64px`) + docked mini player height (`72px`).

## Elevation & Depth

Visual hierarchy is maintained through calibrated tonal stepping and subtle boundary strokes rather than traditional drop shadows.

- **Level 0 (Canvas):** `#20252B` base layer. Receives ambient page content and background transitions.
- **Level 1 (Cards & Rows):** `#292F36` resting surface. Paired with a delicate `1px` outer stroke of `#3A4249` at 40% opacity to preserve crisp boundaries against low-luminance displays.
- **Level 2 (Docked & Elevated):** `#323A42` surface used for the floating mini player, modal sheets, and dropdown action panels. Elevated components feature an ultra-soft ambient occlusion shadow: `0 8px 32px rgba(10, 12, 14, 0.45)`, overlaid with a `1px` top-edge highlight (`#E2E5E5` at 8% opacity) to emulate physical chamfered hardware.
- **Modal Scrim:** Backdrop blur of `16px` combined with a `rgba(20, 24, 28, 0.72)` dim layer to isolate full-screen playback states without pitch-black transitions.

## Shapes

The design system applies a generous, organic curvature engineered to create a welcoming, ergonomic touch experience across mobile screens.

- **Cards & Content Blocks:** Utilize a refined `20px` corner radius (`rounded-lg`), softening album art cards, grouped list cards, and search result items.
- **Floating Mini Player & Sheets:** Adopt an expansive `22px` to `24px` radius to reflect smooth handheld hardware aesthetics.
- **Pill Primitives:** Buttons, filter chips, scrubber thumbs, and audio format badges employ full pill radii (`9999px`), providing distinct contrast against rectangular media containers.

## Components

### Mini Player (Docked & Persistent)
- **Container:** Floats `8px` above the bottom navigation bar. Uses `#323A42` fill, `20px` border radius, `1px` border of `#3A4249`, and subtle ambient shadow.
- **Layout:** `52px` thumbnail on the left (`12px` radius), single-line track title (`#E2E5E5`, `title-md`) stacked over artist name (`#A0AAAF`, `body-sm`), followed by inline Play/Pause and Next controls.
- **Integrated Scrubber:** A hairline `2px` progress indicator along the bottom edge of the container filled with `#8DA9B8`, tracking track playback without taking vertical space.

### Full Audio Scrubber & Controls
- **Scrubber Track:** Unplayed track rendered in `#3A4249` with a height of `4px` (`rounded-full`). Active playback segment rendered in `#8DA9B8`.
- **Thumb:** `14px` circular thumb in `#E2E5E5`, expanding to `18px` with haptic feedback on touch contact.
- **Timestamps:** Left-aligned elapsed time and right-aligned total duration set in `#A0AAAF` (`body-sm`, tabular numbers).

### Buttons
- **Primary Play/Action:** Pill-shaped (`rounded-full`), `#8DA9B8` background, `#20252B` icon/text label (`label-md`, medium weight). Active state scales to `0.97` with a subtle slate glow.
- **Secondary / Ghost:** Transparent background with a `1px` border in `#3A4249`, text and icons rendered in `#E2E5E5`. Pressed background fills to `#292F36`.
- **Icon Buttons:** `44x44px` minimum touch target with centered `24px` iconography in `#E2E5E5`. Inactive secondary action icons use `#A0AAAF`.

### Filter Chips
- **Resting:** `#292F36` container, `1px` border of `#3A4249`, `#A0AAAF` text label (`label-md`), full pill shape (`rounded-full`), `8px 16px` padding.
- **Selected:** `#8DA9B8` fill, `#20252B` text, border drops out to emphasize clear selection.

### Queue Lists & Track Rows
- **Structure:** `64px` height single-row items. 
- **Elements:** Left drag handle (`#A0AAAF`, 24px) for queue reordering, track number or `44px` album art, track details column, and trailing three-dot contextual menu button.
- **Playing State:** Title changes from `#E2E5E5` to `#8DA9B8` with an animated 3-bar miniature equalizer indicator positioned beside the title.
- **Separation:** Transparent divider; items separated solely by vertical layout space (`8px`) or zebra-less surface cards.

### Input Fields
- **Search Bar:** Container filled with `#292F36`, `1px` border in `#3A4249`, `16px` radius (`rounded-md`), `12px 16px` padding.
- **Content:** `#E2E5E5` input text, `#A0AAAF` placeholder text. Leading search icon in `#A0AAAF`.
- **Focus State:** Border shifts cleanly to `#8DA9B8` with zero outer neon ring.

### Android Navigation Bar (M3-Inspired)
- **Container:** Grounded to screen bottom with `#20252B` fill and a fine top border in `#3A4249` (`1px`).
- **Destination Item:** Icon and label in `#A0AAAF` when inactive; selected item displays an elliptical pill indicator in `#323A42` framing the `#8DA9B8` active icon, paired with `#E2E5E5` label text.