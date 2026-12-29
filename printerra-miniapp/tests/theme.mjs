// Run: npx vite build --ssr src/theme.ts --outDir .test-theme
// Then: node tests/theme.mjs
import assert from "node:assert/strict";
globalThis.window={location:{hostname:"localhost"}};
const {readThemePreference,resolveTheme,THEME_STORAGE_KEY}=await import("../.test-theme/theme.js");
assert.equal(THEME_STORAGE_KEY,"printerra.theme");
assert.equal(readThemePreference({getItem:()=>null}),null);
assert.equal(readThemePreference({getItem:()=>"dark"}),"dark");
assert.equal(readThemePreference({getItem:()=>"light"}),"light");
assert.equal(readThemePreference({getItem:()=>"invalid"}),null);
assert.equal(readThemePreference({getItem:()=>{throw Error("Storage blocked")}}),null);
assert.equal(resolveTheme(null,"dark",false),"dark");
assert.equal(resolveTheme(null,"light",true),"light");
assert.equal(resolveTheme(null,undefined,true),"dark");
assert.equal(resolveTheme(null,undefined,false),"light");
assert.equal(resolveTheme("light","dark",true),"light");
assert.equal(resolveTheme("dark","light",false),"dark");
console.log("PASS: theme precedence, validation, and blocked storage handling");
