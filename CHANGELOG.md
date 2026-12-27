# Changelog

## 1.0.8

- Fix manual and automatic cleanup mutating the world's live entity collection during iteration ([#3](https://github.com/snowolf50161/MultiCore-Helper/issues/3)).
- Keep large analysis passes within the bounded queue without silently publishing partial results. Respect the server enable flag for periodic diagnostics and automatic cleanup.
- Clarify what F3 displays, what the worker pool does, and which legacy options are inactive ([#4](https://github.com/snowolf50161/MultiCore-Helper/issues/4)).

## 1.0.7

- Add a client-only 20x20 project icon beside the existing bottom menu row with a four-pixel gap; omit it if the row is full.
- Bundle the existing mod logo locally; no remote image fetching or donation link.
- Require vanilla external-link confirmation before opening the MultiCore Helper CurseForge project.
- Add English, Traditional Chinese and Simplified Chinese project/author tooltips and layout regression tests.
- No gameplay or license changes.
