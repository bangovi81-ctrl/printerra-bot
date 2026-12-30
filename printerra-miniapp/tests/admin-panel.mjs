// npm run build, npx playwright install chromium, node tests/admin-panel.mjs
// Uses a mock Telegram user and API, never a real account.
import {chromium} from "playwright";
import {readFile} from "node:fs/promises";
import {resolve} from "node:path";
import assert from "node:assert/strict";
const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{})});
try {
  for(const role of ["ADMIN","USER","EXECUTOR"]){
    const context=await browser.newContext({viewport:{width:390,height:844}});
    await context.addInitScript(()=>{
      localStorage.setItem("printerra.language","ru");window.Telegram={WebApp:{initData:"mock",ready(){},expand(){},colorScheme:"light"}};});
    const entries=[{telegramId:"101",role:"ADMIN",firstName:"Admin",lastName:null,username:"admin",registered:true,profileActive:true},
      {telegramId:"202",role:"EXECUTOR",firstName:"Executor",lastName:null,username:null,registered:true,profileActive:true}];
    let defaultId="202",calls=0;
    const page=await context.newPage();const errors=[];page.on("pageerror",e=>errors.push(e.message));
    await context.route("**/*",async route=>{
      const req=route.request(),url=new URL(req.url()),path=url.pathname,method=req.method();
      if(url.hostname==="telegram.org")return route.fulfill({status:200,contentType:"application/javascript",body:""});
      if(path==="/api/v1/auth/telegram")return route.fulfill({json:{accessToken:"mock",expiresIn:900,user:{telegramId:101,userId:"1",firstName:"Test",role,active:true}}});
      if(path==="/api/v1/orders")return route.fulfill({json:{orders:[],page:0,totalElements:0,totalPages:0,hasPrevious:false,hasNext:false}});
      if(path.startsWith("/api/v1/auth/admin")){
        calls++;
        assert.equal(req.headers().authorization,"Bearer mock");
        assert.equal(role,"ADMIN");
        if(method==="GET")return route.fulfill({json:{defaultExecutorId:defaultId,users:entries}});
        if(method==="POST"){
          const body=req.postDataJSON();entries.push({telegramId:body.telegramId,role:body.role,firstName:null,lastName:null,username:null,registered:false,profileActive:false});
        }else if(method==="PATCH"){
          const entry=entries.find(u=>path.endsWith("/"+u.telegramId));
          entry.role=req.postDataJSON().role;
          if(entry.telegramId===defaultId&&entry.role==="USER")defaultId=null;
        }else if(method==="DELETE"){
          const index=entries.findIndex(u=>path.endsWith("/"+u.telegramId));
          if(entries[index].telegramId===defaultId)defaultId=null;
          entries.splice(index,1);
        }else if(method==="PUT"){defaultId=req.postDataJSON().telegramId||null;}
        return route.fulfill({status:204,body:""});
      }
      if(path.startsWith("/api/"))return route.fulfill({status:404});
      const relative=path==="/"?"index.html":path.slice(1);
      const mime=relative.endsWith(".js")?"application/javascript":relative.endsWith(".css")?"text/css":relative.endsWith(".webp")?"image/webp":"text/html";
      return route.fulfill({contentType:mime,body:await readFile(resolve("dist",relative))});
    });
    await page.goto("https://printerra.test");
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    const entry=page.getByRole("button",{name:/Админ-панель/});
    if(role==="ADMIN"){
      await entry.click();
      await page.getByRole("heading",{name:"Админ-панель"}).waitFor();
      await page.getByRole("textbox",{name:"Telegram ID",exact:true}).fill("303");
      await page.getByLabel("Роль нового пользователя").selectOption("USER");
      await page.getByRole("button",{name:"Добавить пользователя",exact:true}).click();
      const card=page.locator(".admin-user").filter({hasText:"Telegram ID: 303"});
      await card.waitFor();
      await card.getByLabel("Роль пользователя 303").selectOption("ADMIN");
      await card.getByRole("button",{name:"Сохранить"}).click();
      await page.getByText("Роль изменена",{exact:true}).waitFor();
      await page.waitForFunction(()=>!Array.from(document.querySelectorAll("button")).find(b=>b.textContent==="Добавить пользователя")?.disabled);
      page.once("dialog",d=>d.accept());
      await card.getByRole("button",{name:"Удалить доступ"}).click();
      await card.waitFor({state:"detached"});
      assert.ok(await page.locator(".admin-user").filter({hasText:"Telegram ID: 101"}).getByLabel("Роль пользователя 101").isDisabled());
      const executor=page.locator(".admin-user").filter({hasText:"Telegram ID: 202"});
      // Explicit clearing and re-setting the default, then removing the last executor.
      page.once("dialog",d=>d.accept());
      await page.getByRole("button",{name:"Снять назначение"}).click();
      await page.getByText("Не назначен",{exact:true}).waitFor();
      page.once("dialog",d=>d.accept());
      await executor.getByRole("button",{name:"Исполнитель по умолчанию"}).click();
      await executor.getByText("По умолчанию",{exact:true}).waitFor();
      page.once("dialog",d=>d.accept());
      await executor.getByRole("button",{name:"Удалить доступ"}).click();
      await executor.waitFor({state:"detached"});
      await page.getByText("Не назначен",{exact:true}).waitFor();
      assert.equal(entries.length,1);
      assert.equal(entries[0].role,"ADMIN");
      assert.ok(calls>=7);
    }else{
      assert.equal(await entry.count(),0);assert.equal(calls,0);
    }
    assert.deepEqual(errors,[]);
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
    console.log("PASS:",role);
    await context.close();
  }
}finally{await browser.close();}
