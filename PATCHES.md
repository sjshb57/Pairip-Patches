# Patches

> Generated from `patches-list.json` — **v1.12.3-dev.2** (`dev`) · **6 patches** across **0 apps** · back to [README](README.md)

---

## Universal

| Patch | Details |
|---|---|
| **Fix pairip manifest** | Restores the original Application and removes manifest entries that reference Pairip classes. |
| **Inline pairip call wrappers** | Inlines Pairip's static call-wrapper stubs with numeric or alphanumeric suffixes and removes the stubs. |
| **Remove pairip protection** | Restores Pairip strings and removes Pairip bytecode protection. |
| **Remove pairip resources** | Removes Pairip virtualization assets and splits0.xml. |
| **Restore extracted methods** | Inlines methods hidden in $c&lt;number&gt; helper classes back into the host class, then removes those helper and reflection method-holder classes. |
| **Strip debug info** | Removes .line (line numbers) and .source (source file name) debug data from every class. Optional, disabled by default. |
