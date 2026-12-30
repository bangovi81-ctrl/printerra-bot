// From printerra-miniapp: node tests/file-print-unit.mjs
import assert from "node:assert/strict";
import {execFileSync} from "node:child_process";
import {mkdtempSync,rmSync} from "node:fs";
import {tmpdir} from "node:os";
import {join,resolve} from "node:path";
import {createRequire} from "node:module";
const out=mkdtempSync(join(tmpdir(),"printerra-print-"));
try{
  execFileSync(process.execPath,[resolve("node_modules/typescript/lib/tsc.js"),"--ignoreConfig","--target","ES2022","--module","commonjs","--outDir",out,"src/api/filePrint.ts","src/i18n/locale.ts"],{stdio:"inherit"});
  const require=createRequire(import.meta.url);
  const {emptyPrint,printDraft,printRequest,changePrint,rulesChanged,mugPositions}=require(join(out,"api/filePrint.js"));
  const {sizeText,text}=require(join(out,"i18n/locale.js"));
  const textile={category:"TEXTILE",productType:"CAPS"}, bottle={category:"SUBLIMATION",productType:"BOTTLES"}, mug={category:"SUBLIMATION",productType:"MUGS"}, therm={category:"SUBLIMATION",productType:"THERMAL_MUGS"};
  const d={...emptyPrint(),format:"A4",comment:"Logo"};
  assert.deepEqual(printRequest(d,textile,"SINGLE_IMAGE"),{format:"A4",mugPosition:"NOT_APPLICABLE",comment:"Logo"});
  assert.deepEqual(printRequest({...d,format:"CUSTOM",width:"200",height:"300"},textile,"MULTIPLE_IMAGES"),{format:"CUSTOM",widthMm:200,heightMm:300,mugPosition:"NOT_APPLICABLE",comment:"Logo"});
  assert.equal(printRequest(d,textile,"OTHER").format,"NOT_APPLICABLE");
  const switched=changePrint({...d,file:"same-file"},textile,mug);
  assert.equal(switched.file,"same-file");assert.equal(switched.comment,"Logo");assert.equal(switched.format,"");assert.equal(switched.height,"");
  assert.throws(()=>printRequest(switched,mug,"SINGLE_IMAGE"),/высоту/);
  assert.throws(()=>printRequest({...switched,height:"85"},mug,"SINGLE_IMAGE"),/позицию/);
  assert.throws(()=>printRequest({...switched,height:"0",position:"OPPOSITE_HANDLE"},mug,"SINGLE_IMAGE"),/высоту/);
  for(const [position,label] of Object.entries(mugPositions)){
    for(const p of [mug,therm]){
      assert.deepEqual(printRequest({...switched,height:"85",position},p,"MULTIPLE_IMAGES"),{format:"HEIGHT_MM",heightMm:85,mugPosition:position,comment:"Logo"});
    }
    assert.notEqual(text("ro",label),label);
  }
  assert.deepEqual(printRequest({...switched,height:"120",position:"OPPOSITE_HANDLE"},bottle,"OTHER"),{format:"HEIGHT_MM",heightMm:120,mugPosition:"NOT_APPLICABLE",comment:"Logo"});
  assert.throws(()=>printRequest({...d,comment:"x".repeat(1001)},textile,"SINGLE_IMAGE"),/1000/);
  assert.equal(rulesChanged(mug,therm),false);assert.equal(rulesChanged(bottle,mug),true);
  const stored={size:{format:"HEIGHT_MM",heightMm:85,widthMm:null,displayName:"Высота: 85 мм"},mugPosition:"BEHIND_HANDLE",comment:"File note"};
  assert.deepEqual(printRequest(printDraft(stored),mug,"OTHER"),{format:"HEIGHT_MM",heightMm:85,mugPosition:"BEHIND_HANDLE",comment:"File note"});
  assert.equal(sizeText("ro",stored.size),"Înălțime: 85 mm");
  console.log("File print checks passed: category, all positions, comments, old formats, reset, RU/RO");
}finally{rmSync(out,{recursive:true,force:true})}
