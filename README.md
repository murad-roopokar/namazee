# Namazee Android (Kotlin)
Open this folder in Android Studio. See ../README.md for build, signing and server URL setup.

Package layout (`com.namazee.app`):
* `data/` – Prefs (SharedPreferences), Room DB (schedule items, missed calls), Retrofit API, Repo
* `automation/` – Planner (what sessions exist), Engine (start/end silent + next alarm), SoundController, receivers, missed-call listener, workers
* `ui/` – Splash, Setup, Main (Home / Schedule / Calls fragments), Settings, About, AdManager (ad slot)

Design rule: every trigger calls `Engine.sync()`; it derives the desired state from the cached schedule and sets one exact alarm for the next boundary.
