## Safer spawner editing

Protocol 44 carries the dimension and intended block on each preset shortcut. The server checks rank, current aim, range and loaded target on its main thread. A separate discard action distinguishes an abandoned edit from a clean close. An explicit name clear wins over a name inherited from native spawn data. The saved preset and block schemas are unchanged.

Test all five slots with keyboard and mouse. Bind several presets to the same key in a copy of the options file. Reopen Controls, check unique defaults and verify the red warning on a conflicting edit. Confirm that an unrelated action may still use a restored default. Check quick-load across delayed aim changes, clean close, discard confirmation, name clear, hover and info.

In Controls, assign another action to Shift + NumPad 1 and leave the first preset on NumPad 1. Only the modified action should fire with Shift held. Check the equivalent mouse shortcut too.
