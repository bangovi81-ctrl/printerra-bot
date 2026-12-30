// Run from printerra-miniapp after npm ci: node tests/language-unit.mjs
import assert from "node:assert/strict";
import {execFileSync} from "node:child_process";
import {mkdtempSync,rmSync} from "node:fs";
import {tmpdir} from "node:os";
import {join,resolve} from "node:path";
import {createRequire} from "node:module";
const out=mkdtempSync(join(tmpdir(),"printerra-language-"));
try{
  execFileSync(process.execPath,[resolve("node_modules/typescript/lib/tsc.js"),"--ignoreConfig","--target","ES2022","--module","commonjs","--outDir",out,"src/i18n/locale.ts","src/i18n/messages.ts","src/api/types.ts"],{stdio:"inherit"});
  const require=createRequire(import.meta.url);
  const {text,errorText,readLanguage,sizeText,byteText,intlLocale,parseLanguage}=require(join(out,"i18n/locale.js"));
  const {romanian}=require(join(out,"i18n/messages.js"));
  for(const [source,target] of Object.entries(romanian)){
    assert.ok(target.trim(),source);
    assert.doesNotMatch(target,/[А-Яа-яЁё]/,source);
    const placeholders=s=>[...s.matchAll(/\{\w+\}/g)].map(x=>x[0]).sort();
    assert.deepEqual(placeholders(source),placeholders(target),source);
    assert.equal(text("ru",source),source);
    assert.equal(text("ro",source),target);
  }
  assert.equal(readLanguage({getItem:()=>null}),"ro");
  assert.equal(readLanguage({getItem:()=> "ru"}),"ru");
  assert.equal(readLanguage({getItem:()=> "other"}),"ro");
  assert.equal(readLanguage({getItem:()=>{throw Error("disabled")}}),"ro");
  assert.equal(parseLanguage("ro"),"ro");
  assert.equal(text("ro","Заказ № {id}",{id:12345}),"Comanda nr. 12345");
  assert.match(text("ro","Скачать {name}",{name:"{name}.png"}),/\{name\}\.png/);
  assert.equal(errorText("ru","Неверный номер"),"Неверный номер");
  assert.match(errorText("ro","Ошибка сервера (503)."),/503/);
  assert.match(errorText("ro","Пользователь не найден: 123"),/123/);
  assert.doesNotMatch(errorText("ro","unknown internal detail"),/unknown/);
  assert.equal(sizeText("ro",{format:"CUSTOM",widthMm:210,heightMm:300,displayName:"210 × 300 мм"}),"210 × 300 mm");
  assert.equal(sizeText("ru",{format:"A4",widthMm:210,heightMm:297,displayName:"A4"}),"A4");
  assert.equal(sizeText("ro",{format:"NOT_APPLICABLE",widthMm:null,heightMm:null,displayName:"Не требуется"}),"Nu este necesar");
  assert.match(byteText("ro",200000),/ KB$/);
  assert.equal(intlLocale("ro"),"ro-MD");
  console.log("Language unit checks passed ("+Object.keys(romanian).length+" translations)");
}finally{rmSync(out,{recursive:true,force:true})}
