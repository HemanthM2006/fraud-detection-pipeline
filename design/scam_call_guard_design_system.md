---
name: "Scam Call Guard Design System"
description: "Calm, trustworthy Material 3 mobile design system for Scam Call Guard, built for stressed and elderly users in India."
---

## Overview

Scam Call Guard is a native Android (Kotlin, Material 3, Android 11+, portrait) phone app that detects calls from unsaved numbers, listens on-device, and warns live if a call looks like a scam. Because users may be elderly, non-technical, or actively pressured during a phone call, the interface prioritizes calm confidence, immediate scannability, generous 48dp+ touch targets, and unmistakable risk communication.

The visual language follows a **Corporate / Modern** Material 3 foundation in a **comprehensive dark theme**: deep restful indigos (`#1E2A5E`, `#B9C3FF`) paired with deep charcoal surfaces (`#131317` to `#343438`), high-contrast light neutral typography (`#E4E1E7`, `#C6C5D1`), one clean humanist-geometric typeface at large, legible sizes, and strict semantic restraint.

### Do's and Don'ts

- **Do** reserve green, amber, and red exclusively for call risk and protection status (`Protected/Normal`, `Review`, `Alert`), and **always** pair risk color with both an icon and explicit words.
- **Do** maintain at least `48px` (`48dp`) minimum height/width on all interactive touch targets (buttons, list rows, icon buttons, dialer keys, nav items).
- **Do** keep one clear primary action per screen so stressed users never hesitate.
- **Do** use `tabular-nums` for phone numbers, timers, timestamps, pairing codes, and evaluation metrics.
- **Don't** ever state or imply that a call is "certainly" or "100%" a scam; use calibrated language such as "Likely SCAM", "Review", or "May be a scam".
- **Don't** include hacker imagery, ML/AI jargon, fake accuracy percentages, or decorative pulsing dots.
- **Don't** use pure `#000000` in dark mode or ungrouped generic colors.

## Colors

Deep restful indigo (`#B9C3FF` primary, `#1E2A5E` primary container) anchors trust, navigation, and primary actions against deep charcoal surfaces (`#131317` → `#1B1B1F` → `#1F1F23` → `#2A2A2E`) and high-contrast light neutrals (`#E4E1E7`, `#C6C5D1`). Semantic risk colors (`risk-safe`, `risk-review`, `risk-alert`) are strictly reserved for protection and scam-risk states.

- **Primary:** Restful indigo (`#B9C3FF` / `#1E2A5E`) for primary CTAs, active navigation indicators, and brand trust.
- **Surfaces:** Deep charcoal neutrals (`#131317` to `#343438`, with `#0E0E12` lowest container) for low-light comfort without pure black glare. Light mode tokens (`#FBF8FE` to `#EAE7EC`) remain defined for system-level parity.
- **Risk Safe (Green):** `Protected` / `Normal` status, passed self-tests, safe verdict.
- **Risk Review (Amber):** `Review` status with a one-line reason, paused/limited protection, or caution states.
- **Risk Alert (Red):** `Alert` status (`Likely SCAM`), missed scam calls, permission denied, or destructive actions. Once triggered on a live call, Alert stays red until the call ends.

```yaml
colors:
  light:
    primary: "#061449"
    on-primary: "#FFFFFF"
    primary-container: "#1E2A5E"
    on-primary-container: "#D8E0FF"
    secondary: "#595D74"
    on-secondary: "#FFFFFF"
    secondary-container: "#DEE1FD"
    on-secondary-container: "#161A2E"
    tertiary: "#2C1300"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFDCC4"
    on-tertiary-container: "#2F1400"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#410002"
    background: "#FBF8FE"
    on-background: "#1B1B1F"
    surface: "#FBF8FE"
    surface-dim: "#DBD9DE"
    surface-bright: "#FBF8FE"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F5F2F8"
    surface-container: "#EFEDF2"
    surface-container-high: "#EAE7EC"
    surface-container-highest: "#E4E1E7"
    on-surface: "#1B1B1F"
    surface-variant: "#E2E1ED"
    on-surface-variant: "#45464F"
    outline: "#767680"
    outline-variant: "#C6C5D1"
    inverse-surface: "#303034"
    inverse-on-surface: "#F2F0F5"
    inverse-primary: "#B9C3FF"
    risk-safe: "#146C2E"
    on-risk-safe: "#FFFFFF"
    risk-safe-container: "#D8F3DC"
    on-risk-safe-container: "#0A3D18"
    risk-review: "#9A5B00"
    on-risk-review: "#FFFFFF"
    risk-review-container: "#FEF0D1"
    on-risk-review-container: "#5C3400"
    risk-alert: "#B3261E"
    on-risk-alert: "#FFFFFF"
    risk-alert-container: "#F9DEDC"
    on-risk-alert-container: "#601410"
  dark:
    primary: "#B9C3FF"
    on-primary: "#202C60"
    primary-container: "#1E2A5E"
    on-primary-container: "#DDE1FF"
    secondary: "#C2C5E0"
    on-secondary: "#2B2F44"
    secondary-container: "#44485E"
    on-secondary-container: "#DEE1FD"
    tertiary: "#FBB887"
    on-tertiary: "#4E2601"
    tertiary-container: "#693C14"
    on-tertiary-container: "#FFDCC4"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131317"
    on-background: "#E4E1E7"
    surface: "#131317"
    surface-dim: "#131317"
    surface-bright: "#39393D"
    surface-container-lowest: "#0E0E12"
    surface-container-low: "#1B1B1F"
    surface-container: "#1F1F23"
    surface-container-high: "#2A2A2E"
    surface-container-highest: "#343438"
    on-surface: "#E4E1E7"
    surface-variant: "#45464F"
    on-surface-variant: "#C6C5D1"
    outline: "#90909A"
    outline-variant: "#45464F"
    inverse-surface: "#E4E1E7"
    inverse-on-surface: "#303034"
    inverse-primary: "#505B92"
    risk-safe: "#6DD58C"
    on-risk-safe: "#003915"
    risk-safe-container: "#0F5223"
    on-risk-safe-container: "#C4EED0"
    risk-review: "#FFB951"
    on-risk-review: "#452600"
    risk-review-container: "#633900"
    on-risk-review-container: "#FFDEAD"
    risk-alert: "#F2B8B5"
    on-risk-alert: "#601410"
    risk-alert-container: "#8C1D18"
    on-risk-alert-container: "#F9DEDC"
```

## Typography

A single clean typeface, **Plus Jakarta Sans**, is used across all UI copy for effortless reading by elderly and stressed users. Sizes are intentionally generous (16px body default, 14px minimum for secondary metadata). **Spline Sans Mono** is used strictly for pairing codes and debug score telemetry.

```yaml
typography:
  display-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 48px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first portrait layout (`390px` standard viewport) built on a strict **8dp (`8px`) grid** with a `4px` half-step for tight icon-to-label pairing. Outer page margins are `16px` (`page-margin`), card internal padding is `16px` (`gutter-md`) or `24px` (`gutter-lg`), and major section gaps are `24px`.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **tonal surface layers** (`surface` → `surface-container-low` → `surface-container` → `surface-container-high`) rather than heavy drop shadows. Modal dialogs, bottom sheets, and full-screen alert cards use `surface-container-high` or `surface-container-lowest` with subtle `outline-variant` borders (`1px`) when separation against a matching surface is needed.

## Shapes

Generous, friendly Material 3 corner radii soften the interface and keep touch targets inviting: `12px` for inputs and list tiles, `16px` for standard cards, `24px` for hero status cards and bottom sheets, and `9999px` (`full`) for pills, risk badges, dialer buttons, and primary action buttons.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  2xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Motion is calm, purposeful, and never distracting. Interactive button presses settle in `100ms`. State transitions (such as `Protected` to `Review` or `Alert`) use smooth `250ms` deceleration. Live call listening uses a gentle, slow `2400ms` breathing ring around the protection icon—never frantic or alarmist—and respects `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
  listening-pulse:
    duration: 2400ms
    delay: 0ms
    timingFunction: ease-in-out
```

## Voice & Content Strategy

- **Tone of voice:** Calm, direct, respectful, and reassuring. Never alarmist except during a red `Alert`, where copy is short, imperative, and crystal clear.
- **Capitalisation:** Sentence case for all headings, buttons, labels, and list items.
- **Terminology:** Always use `Protected`, `Review`, and `Alert` for risk states; `Unsaved number` for unknown callers; `Clean capture` for wireless-debugging audio capture; `Lite mode` for call-screening-only fallback. Never say "100% scam" or "guaranteed fraud".
- **Button labels:** Verb-first, outcome-clear (`Set as default phone app`, `End call`, `Mark as scam`, `Run voice test`).
- **Numbers & times:** Indian phone formatting (`+91 98201 44512`), 12-hour clock (`10:42 AM`), call durations (`02:14`) with `tabular-nums`.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
