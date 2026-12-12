# Redstone RF wiring

An **RF Transmitter** sends a redstone input to every loaded **RF Receiver** tuned to the same frequency in the same dimension. Configure the blocks in their screens as a Developer. The mod has no `/rf` command.

## Wire a first circuit

1. Place a transmitter next to a lever or another redstone source. Start with the source off.
2. Right-click the transmitter with an empty hand, enter a whole number from **1 to 1,000,000 Hz** and select **Save** or press **Enter**. New devices default to 1 Hz. Use a distinct frequency for each independent circuit.
3. Mount a receiver on a sturdy face. Set the same frequency and save. Keep both chunks loaded.
4. Connect a lamp to the receiver. Switch the lever on and off. The lamp should follow the lever. Once it does, connect the actual redstone circuit.

The server accepts frequency changes from Developers within 16 blocks, measured by adding the absolute X, Y and Z differences. The screen's sending message appears before the server processes the change.

## Signal behavior

- Any positive input produces full receiver output (15). A weaker input does not dim the output.
- With multiple transmitters on one frequency, the output stays on while **any** loaded transmitter has power. Switch every source off to test the falling edge.
- Power changes reach loaded receivers at the end of the level tick. The receiver checks its channel again on load or retuning.
- Blocks save their frequencies. Unloading or removing a transmitter removes its contribution. RF never loads a distant chunk to deliver a signal.
- The same frequency can be reused independently in different dimensions and dungeon instances.

## Troubleshooting

If the lamp never lights, check the two frequencies, the receiver's mounting face, the loaded chunks and the dimension. Toggle the source after placement. If the lamp stays on, look for another powered transmitter on the same frequency, especially the default 1 Hz.

If the lamp works but a door stays closed, inspect its [lock](../Doors/Door_and_Key_Systems.md). If a Dungeoneer cannot press a button or use a lever, inspect the [region's redstone rule](../regions/Region_Protection_Guide.md). Allowing switches still reserves RF configuration for Developers.
