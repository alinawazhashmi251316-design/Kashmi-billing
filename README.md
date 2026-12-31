# Kashmi Billing (Android)

Native Android (Kotlin + Jetpack Compose) rewrite of the **Kashmi Electric Store — Billing App** (`alinawazhashmi251316-design/Kashmi-billing`).

## Features
- **Bill Builder**: Store header (`M/s KASHMI ELECTRIC STORE`), customer details, date picker, itemized rows with live calculations, discount and GST computation, auto-saved local draft, and digital Urdu signature (`سرفراز احمد`).
- **Bill Image Scanner**: Preserves the original `/scan` bill extraction feature using **Firebase AI Logic** (`gemini-4-hydrogen` with `gemini-3.5-flash-lite` fallback) and zero-permission Android Photo Picker to extract bill number, HSN codes, nug count, total amount, and cancelled status.
- **Saved Bills History**: Local Room SQLite storage for saved bills with Load/Delete and compatible JSON backup Export/Import via Android Storage Access Framework.
- **Quick Items (Rate List)**: Save frequently sold items with rates and insert them into the active bill with one tap.
- **Print & Share**: Native Android `PrintManager` PDF generation supporting **Standard / A4** and **Thermal 80mm** layouts (including the Urdu digital signature), plus WhatsApp invoice sharing with system share sheet fallback.
