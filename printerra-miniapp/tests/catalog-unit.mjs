// Run: node tests/catalog-unit.mjs (after npm ci).
import assert from "node:assert/strict";
import {execFileSync} from "node:child_process";
import {mkdtempSync,rmSync} from "node:fs";
import {tmpdir} from "node:os";
import {join,resolve} from "node:path";
import {createRequire} from "node:module";
const out=mkdtempSync(join(tmpdir(),"printerra-catalog-"));
try{
  execFileSync(process.execPath,[resolve("node_modules/typescript/lib/tsc.js"),"--ignoreConfig","--target","ES2022","--module","commonjs","--outDir",out,"src/api/productCatalog.ts","src/i18n/messages.ts"],{stdio:"inherit"});
  const require=createRequire(import.meta.url);
  const {catalog,categories,productDraft,productMetadata,emptyProduct,paymentDraft,paymentChoices,paymentNames,categoryNames,productLabel}=require(join(out,"api/productCatalog.js"));
  const {romanian}=require(join(out,"i18n/messages.js"));
  assert.equal(catalog.TEXTILE.length,15);
  assert.equal(catalog.SUBLIMATION.length,17);
  assert.equal(new Set([...catalog.TEXTILE,...catalog.SUBLIMATION].map(x=>x.code)).size,32);
  for(const category of categories){
    assert.ok(romanian[categoryNames[category]]);
    for(const product of catalog[category]){
      assert.equal(productLabel(product.code),product.label);
      assert.ok(romanian[product.label]);
      assert.deepEqual(productMetadata({category,productType:product.code,productName:" Product "}),{
        category,productType:product.code,productName:"Product"});
    }
  }
  for(const value of paymentChoices)assert.ok(romanian[paymentNames[value]]);
  assert.deepEqual(paymentChoices,["PAID","UNPAID"]);
  assert.equal(paymentDraft("UNSPECIFIED"),"");
  assert.deepEqual(productDraft({category:"UNSPECIFIED",productType:"UNSPECIFIED",productName:""}),emptyProduct());
  assert.throws(()=>productMetadata(emptyProduct()),/категорию/);
  assert.throws(()=>productMetadata({category:"TEXTILE",productType:"MUGS",productName:"Mug"}),/тип товара/);
  assert.throws(()=>productMetadata({category:"SUBLIMATION",productType:"MUGS",productName:" "}),/название товара/);
  assert.throws(()=>productMetadata({category:"SUBLIMATION",productType:"MUGS",productName:"a".repeat(256)}),/название товара/);
  console.log("Catalog checks: 32 products, 2 payment choices, RU/RO labels, validation and historical data");
}finally{rmSync(out,{recursive:true,force:true})}
