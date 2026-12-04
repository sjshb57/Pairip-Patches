# Patches

> Generated from `patches-list.json` — **v1.12.0** (`main`) · **6 patches** across **0 apps** · back to [README](README.md)

---

## Universal

| Patch                           | Details                                                                                                                                              |
|---------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Fix pairip manifest**         | Restores the original Application and removes manifest entries that reference Pairip classes.                                                        |
| **Inline pairip call wrappers** | Inlines pairip's static call-wrapper stubs ($&lt;number&gt;) back into their call sites and removes the stubs.                                       |
| **Remove pairip protection**    | Restores Pairip strings and removes Pairip bytecode protection.                                                                                      |
| **Remove pairip resources**     | Removes Pairip virtualization assets and splits0.xml.                                                                                                |
| **Restore extracted methods**   | Inlines methods hidden in $c&lt;number&gt; helper classes back into the host class, then removes unused helper and reflection method-holder classes. |
| **Strip debug info**            | Removes .line (line numbers) and .source (source file name) debug data from every class. Optional, disabled by default.                              |
