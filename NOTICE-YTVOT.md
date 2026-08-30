# YaVoi modification notice

YaVoi is an independent experimental Xposed adaptation created on 2026-08-30. It is not an
official NexAlloy, Morphe, ReVanced, Yandex, YouTube, or YaVoT release.

The YaVoT player-button integration was modified to register directly with runtime Xposed hooks
instead of Morphe's patched-APK AddOnApi. The translation engine remains derived from YaVoT
v1.1.4. The module defaults to standard voices so no OAuth token or third-party authentication
page is required for its basic English-to-Russian use case.

See `LICENSE`, `vendor/yavot/LICENSE`, and `vendor/yavot/NOTICE` for licensing terms and retained
attribution requirements.
