# Agent Guidelines

## Git Commits

- Never add `Co-authored-by` trailers or credit the AI agent as an author or co-author in commit messages.
- All commits must be authored solely by the repository owner.

## Translations

- Olauncher Plus ships in every language listed in `app/src/main/res/xml/locales_config.xml`. The in-app language picker reads that file, so keep the two in sync.
- Every new user-visible string must be added to `app/src/main/res/values/strings.xml` and translated into every `app/src/main/res/values-*/strings.xml`. Do not leave English fallbacks in the locale files.
- Never hardcode user-visible text in Kotlin or XML. Use `R.string` resources, including toasts, hints, menu labels, and dialog text.
- Strings that must not change, such as brand names and layout IDs, use `translatable="false"`. Do not use it for UI text.
- New locales need a `values-<lang>/strings.xml` file and an entry in `locales_config.xml`.
