# Patches

> Generated from `patches-list.json` — **v1.12.0** (`main`) · **4 patches** across **0 apps** · back to [README](README.md)

---

## Universal

| Patch | Details |
|---|---|
| **Inline pairip call wrappers** | Inlines pairip's static call-wrapper stubs ($&lt;number&gt;) back into their call sites and removes the stubs. |
| **Remove pairip protection** | Restores obfuscated strings and removes pairip bytecode protection. |
| **Restore extracted methods** | Inlines methods hidden in $c&lt;number&gt; helper classes back into the host class, then removes those helper and reflection method-holder classes. |
| **Strip debug info** | Removes .line (line numbers) and .source (source file name) debug data from every class. Optional, disabled by default. |
