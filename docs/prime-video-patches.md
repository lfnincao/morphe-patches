# Prime Video patches

The original Prime Video speed control, ad-skipping, and shared-permission patches were written by Hoo-dles and adapted for this fork from [Hoo-dles' Morphe patches](https://codeberg.org/hoodles/morphe-patches). The import uses [public mirror commit `164e12c`](https://github.com/Luen/hoodles-morphe-patches/tree/164e12c87bab01aa22aff9c2023b1fe7f35bd51c). The original GPLv3 copyright notices are retained.

The target is the Android phone/tablet app `com.amazon.avod.thirdpartyclient`, version `3.0.452.1047`. This does not target the separate Android TV package. Enable **Rename shared permissions** only if another Amazon app causes an installation conflict; renaming can affect shared Amazon-app functionality.

In the player's playback-speed menu, swipe the speed row for the additional values. The normal-speed and 0.75× options remain, and the faster choices advance by 0.05× to 2.00×. This uses the native speed selector rather than adding a separate slider overlay.
