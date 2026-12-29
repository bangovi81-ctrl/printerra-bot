// Build: npx vite build --ssr src/api/fileHandling.ts --outDir .test-file-handling
// Run: node tests/file-handling.mjs
import assert from "node:assert/strict";
import {pathToFileURL} from "node:url";
import {resolve} from "node:path";
const modulePath=pathToFileURL(resolve(process.argv[2]||".test-file-handling/fileHandling.js")).href;
const file={fileId:"11111111-2222-4333-8444-555555555555",originalName:"image.PNG"};
const bytes=new Uint8Array([1,2,3,4]);
let nativeRequest, externalURL, output=[], requests=[], pickOptions;
globalThis.location=new URL("https://printerra.test");
globalThis.window={location:globalThis.location,isSecureContext:true};
globalThis.fetch=async (path,options)=>{
  requests.push({path,options});
  assert.equal(options.headers.get("Authorization"),"Bearer test-jwt");
  if(path.endsWith("/download-ticket"))
    return Response.json({path:"/api/v1/orders/downloads/"+"x".repeat(43),expiresInSeconds:300});
  return new Response(bytes,{headers:{"Content-Type":"application/octet-stream"}});
};
window.showSaveFilePicker=async options=>{
  pickOptions=options;
  assert.equal(requests.length,0,"Picker precedes network fetch");
  return {createWritable:async()=>new WritableStream({write(chunk){output.push(...chunk)}})};
};
const browser=await import(modulePath+"?browser");
for(const ext of ["PNG","JPG","JPEG","SVG","WEBP","GIF","TIFF","AVIF"])assert.ok(browser.imageMime("design."+ext));
for(const ext of ["PDF","PSD","SVGZ","CDR","ZIP","DOCX","constructor"])assert.equal(browser.imageMime("file."+ext),undefined);
assert.equal(await browser.saveInBrowser("test-jwt",12345,file),"saved");
assert.deepEqual(pickOptions,{suggestedName:"image.PNG"});
assert.deepEqual(output,[...bytes]);
window.showSaveFilePicker=async()=>{throw new DOMException("cancel","AbortError")};
let prior=requests.length;
assert.equal(await browser.saveInBrowser("test-jwt",12345,file),"cancelled");
assert.equal(requests.length,prior);
const blob=await browser.previewImage("test-jwt",12345,file,new AbortController().signal);
assert.equal(blob.type,"image/png");
assert.deepEqual([...new Uint8Array(await blob.arrayBuffer())],[...bytes]);
window.Telegram={WebApp:{initData:"mock",platform:"android",isVersionAtLeast:()=>true,
  downloadFile(params,callback){nativeRequest=params;callback(true)},openLink(url){externalURL=url}}};
const mobile=await import(modulePath+"?mobile");
assert.equal(await mobile.saveInBrowser("test-jwt",12345,file),"prepared");
const ticket=await mobile.prepareDownload("test-jwt",12345,file);
assert.ok(mobile.requestNativeDownload(ticket,file.originalName,accepted=>assert.equal(accepted,true)));
assert.deepEqual(nativeRequest,{url:"https://printerra.test/api/v1/orders/downloads/"+"x".repeat(43),file_name:"image.PNG"});
mobile.openPreparedDownload(ticket,file.originalName);
assert.equal(externalURL,nativeRequest.url);
assert.throws(()=>mobile.openPreparedDownload({...ticket,expiresAt:0},file.originalName),/истекла/);
console.log("PASS: image-only whitelist, preview bytes, save picker, cancellation, signed URL, Telegram request and fallback.");
