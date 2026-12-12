## Independent spawners

The emitted entity’s canonical coordinate marker belongs to its physical spawning block. Newly emitted mobs also remember their original dimension. Legacy single-owner mobs continue to use the existing coordinate tag. Older conflicting tags stay on the entity for investigation and cannot trigger a live edit or an arbitrary fallback loot lookup. Diagnostic examples are capped at eight per loaded dimension with a summary on unload.

No world scan or file migration is needed. Normal preset reads leave the original file alone. On explicit save and application, strip only internal coordinate markers in the detached spawn description, including its weighted choices and passengers. Older versions ignore the new dimension field but lack protection against conflicting owners.

**Licensed checks** — Apply one Silverfish preset to two existing blocks, a WorldEdit copy and ten independent blocks. Name one Tater and the other Tot. Check current and new mobs after movement, unloading and restart, including a mounted variant. Compare command, editor and shortcut paths. Check that the library file still matches its original content.
