# Prime Video patches

The Prime Video speed control, ad-skipping and shared-permission patches were originally written by Hoo-dles. This revision is based on the supplied [Hoo-dles Codeberg snapshot at `a30d071`](https://codeberg.org/hoodles/morphe-patches/commit/a30d071c813f2b5dd719861804f13752630e2c9d) (bundle version 1.47.1). The original GPLv3 copyright notices are retained.

The target is the Android phone/tablet app `com.amazon.avod.thirdpartyclient`, version `3.0.470.1047` (version code `470001047`, Android 9+). The separate Android TV app is not supported. **Rename shared permissions** stays opt-in in this fork because it can affect shared features across Amazon apps. It addresses duplicate permission declarations, not an APK signing-key mismatch.

In the player's playback-speed menu, swipe the speed row for the additional values. The normal-speed and 0.75× options remain, and faster choices advance in 0.05× steps to 2.00×. The patch gives the same speeds to the native menu and both playback engines' audio capability checks, so the app can still hide speeds unsupported by the device or content. The player’s top bar and menu both display the exact custom rate, using the device’s number format.

To update an already-patched install without losing its data, use the same Morphe signing key and do not install an older version than the one on the device. A patched APK cannot update an Amazon-signed stock install in place.
