import {useCallback,useEffect,useLayoutEffect,useRef,useState} from "react";
import type {Filter,Login,Order,Page,User} from "./api/types";
import {roleNames} from "./api/types";
import AdminPanel from "./components/AdminPanel";
import {ApiError,errorMessage,getOrder,listOrders,login} from "./api/client";
import {configureTelegram,telegram,testLoginAllowed} from "./telegram";
import CreateForm from "./components/CreateForm";
import OrderDetail from "./components/OrderDetail";
import OrderCard from "./components/OrderCard";
import Icon from "./components/Icon";
import Brand from "./components/Brand";
import ThemeSwitch from "./components/ThemeSwitch";
import LanguageSwitch from "./components/LanguageSwitch";
import {useI18n} from "./i18n/LanguageProvider";
import {useTheme} from "./theme";
type View="list"|"create"|"search"|"detail"|"admin";
const filters: {key:Filter;label:string}[]=[{key:"ALL",label:"Все"},{key:"OPEN",label:"Открытые"},{key:"IN_PROGRESS",label:"В процессе"},{key:"CLOSED",label:"Закрытые"}];
function LoginScreen({onLogin,message}:{onLogin:(s:Login)=>void;message:string}) {
  const {t,error:localizedError}=useI18n();
  const [busy,setBusy]=useState(false),[error,setError]=useState(message),[testData,setTestData]=useState("");
  const inFlight=useRef(false),autoStarted=useRef(false);
  const authenticate=useCallback(async (input:string)=>{
    if(inFlight.current)return;
    inFlight.current=true; setBusy(true);setError("");
    try{
      let initData=input.trim();
      if(initData.startsWith("{")){const value=JSON.parse(initData);if(typeof value.initData!=="string")throw Error("В JSON отсутствует initData.");initData=value.initData;}
      if(!initData)throw Error("Нет данных авторизации Telegram.");
      onLogin(await login(initData));
    }catch(e){setError(errorMessage(e));}finally{inFlight.current=false;setBusy(false);}
  },[onLogin]);
  useEffect(()=>{if(telegram?.initData&&!autoStarted.current&&!message){autoStarted.current=true;void authenticate(telegram.initData);}},[authenticate,message]);
  return <main className="login-shell"><div className="login-brand-row"><Brand/><LanguageSwitch/></div><div className="login-card"><div className="login-icon"><Icon name="lock"/></div><h1>{t("Рабочее пространство")}</h1><p>{t("Войдите через Telegram, чтобы управлять заказами на DTF-печать.")}</p>
    {busy?<p role="status" className="inline-info">{t("Авторизация…")}</p>:telegram?.initData?<button className="primary" onClick={()=>authenticate(telegram?.initData || "")}>{t("Войти через Telegram")}</button>:<p className="inline-info">{t("Откройте приложение из меню вашего Telegram-бота.")}</p>}
    {error&&<div className="error" role="alert">{localizedError(error)}<small>{t("Если данные устарели, закройте Mini App и откройте заново.")}</small></div>}
    {telegram?.initData&&message&&telegram.close&&<button className="secondary" onClick={()=>telegram?.close?.()}>{t("Закрыть приложение")}</button>}
    {testLoginAllowed&&!telegram?.initData&&<form className="stack test-login" onSubmit={e=>{e.preventDefault();void authenticate(testData);}}><h2>{t("Локальное тестирование")}</h2><label>{t("Подписанный initData или JSON")}<textarea required rows={4} value={testData} onChange={e=>setTestData(e.target.value)} placeholder='{"initData":"…"}' autoComplete="off" spellCheck={false}/></label><button className="secondary" disabled={busy} type="submit">{t("Войти с тестовыми данными")}</button><small>{t("Только localhost. Подпись по-прежнему проверяет Authorization.")}</small></form>}
  </div></main>;
}
export default function App(){
  const {t,error:localizedError}=useI18n();
  const [session,setSession]=useState<Login|null>(null),[loginMessage,setLoginMessage]=useState("");
  const [view,setView]=useState<View>("list"),[backView,setBackView]=useState<"list"|"search">("list"),[order,setOrder]=useState<Order|null>(null);
  const [filter,setFilter]=useState<Filter>("ALL"),[page,setPage]=useState(0),[data,setData]=useState<Page|null>(null),[loading,setLoading]=useState(false),[listError,setListError]=useState(""),[revision,setRevision]=useState(0);
  const [searchId,setSearchId]=useState(""),[searchError,setSearchError]=useState(""),[searchBusy,setSearchBusy]=useState(false),[dirty,setDirty]=useState(false),[formBusy,setFormBusy]=useState(false),[toast,setToast]=useState("");
  const token=session?.accessToken;
  useLayoutEffect(()=>configureTelegram(),[]);
  const {theme,toggleTheme}=useTheme();
  useEffect(()=>{window.scrollTo({top:0,behavior:"instant"});},[view]);
  const acceptLogin=useCallback((login:Login)=>{setSession(login);setView("list");setFilter("ALL");setPage(0);setLoginMessage("");setDirty(false);setFormBusy(false);setData(null);setOrder(null);},[]);
  const expire=useCallback(()=>{setSession(null);setLoginMessage("Сессия истекла. Откройте приложение заново.");setOrder(null);setDirty(false);},[]);
  const onFailure=useCallback((e:unknown)=>{if(e instanceof ApiError&&e.status===401){expire();return true;}return false;},[expire]);
  useEffect(()=>{if(!session)return;const timeout=window.setTimeout(expire,Math.max(1,session.expiresIn)*1000);return ()=>window.clearTimeout(timeout);},[session,expire]);
  useEffect(()=>{
    if(!token||view!=="list")return;
    const controller=new AbortController();setLoading(true);setListError("");
    listOrders(token,filter,page,controller.signal).then(result=>{if(!controller.signal.aborted){setData(result);if(result.orders.length===0&&page>0&&!result.hasNext){setPage(Math.max(0,result.totalPages-1));}}})
      .catch(e=>{if(!controller.signal.aborted&&!onFailure(e))setListError(errorMessage(e));})
      .finally(()=>{if(!controller.signal.aborted)setLoading(false);});
    return()=>controller.abort();
  },[token,view,filter,page,revision,onFailure]);
  useEffect(()=>{if(!toast)return;const timer=window.setTimeout(()=>setToast(""),3500);return()=>window.clearTimeout(timer);},[toast]);
  function canNavigate(){
    if(formBusy||searchBusy)return false;
    if(!dirty)return true;
    return window.confirm(t(view==="create"?"Отменить незавершённый заказ?":"Выйти без сохранения изменений?"));
  }
  function navigate(next:View){
    if(next==="admin"&&session?.user.role!=="ADMIN")return;
    if(view===next||!canNavigate())return;
    setDirty(false);setView(next);setSearchError("");setListError("");
  }
  function goHome(){
    if(!canNavigate())return;
    setDirty(false);setOrder(null);setView("list");setBackView("list");
    setFilter("ALL");setPage(0);setSearchId("");setSearchError("");setListError("");
    setRevision(n=>n+1);
    window.scrollTo({top:0,behavior:"instant"});
  }
  function open(o:Order,from:"list"|"search"){setOrder(o);setBackView(from);setView("detail");}
  async function find(){if(!token||searchBusy)return;setSearchError("");if(!/^[1-9]\d{4}$/.test(searchId)){setSearchError("Введите пятизначный ID.");return;}setSearchBusy(true);try{open(await getOrder(token,Number(searchId)),"search");}catch(e){if(!onFailure(e))setSearchError(errorMessage(e));}finally{setSearchBusy(false);}}
  if(!session)return <LoginScreen onLogin={acceptLogin} message={loginMessage}/>;
  const user:User=session.user;
  const selectedView=view==="detail"||view==="admin"?"list":view;
  return <div className="app">
    <header className="topbar"><Brand onHome={goHome} disabled={formBusy||searchBusy}/><div className="topbar-controls"><LanguageSwitch/><div className="profile"><div><strong>{user.firstName}</strong><small>{t(roleNames[user.role])}</small></div><span className="avatar">{user.firstName.slice(0,1).toUpperCase()}</span></div></div></header>
    <main className="main">
      {view==="list"&&<div className="screen">
        <div className="section-row list-title"><div><h1>{t("Заказы")}</h1>{data&&!loading&&!listError&&<p className="muted">{t("Найдено: {count}",{count:data.totalElements})}</p>}</div><div className="list-title-actions"><ThemeSwitch theme={theme} onToggle={toggleTheme}/><button className="icon-button refresh" aria-label={t("Обновить заказы")} disabled={loading} onClick={()=>setRevision(n=>n+1)}><Icon name="refresh"/></button></div></div>
        <button className="create-action" onClick={()=>navigate("create")}><span className="create-icon"><Icon name="plus"/></span><span><strong>{t("Новый заказ")}</strong><small>{t("Добавить файлы и данные клиента")}</small></span><Icon name="next"/></button>
        {user.role==="ADMIN"&&<button type="button" className="admin-entry panel" onClick={()=>navigate("admin")}><span className="admin-entry-icon"><Icon name="users"/></span><span><strong>{t("Админ-панель")}</strong><small>{t("Пользователи и права доступа")}</small></span><Icon name="next"/></button>}
        <div className="filters" aria-label={t("Фильтр заказов")}>{filters.map(f=><button key={f.key} className={"pill "+(filter===f.key?"selected":"")} aria-pressed={filter===f.key} onClick={()=>{setFilter(f.key);setPage(0);}}>{t(f.label)}</button>)}</div>
        {loading?<div className="empty" role="status"><div className="spinner"/>{t("Загрузка заказов…")}</div>:listError?<div className="panel stack"><p className="error" role="alert">{localizedError(listError)}</p><button className="secondary" onClick={()=>setRevision(n=>n+1)}>{t("Повторить")}</button></div>:data?.orders.length?<><div className="order-list">{data.orders.map(o=><OrderCard key={o.orderId} order={o} onOpen={()=>open(o,"list")}/>)}</div>
        <div className="pagination"><button className="secondary" aria-label={t("Предыдущая страница")} disabled={!data.hasPrevious} onClick={()=>setPage(n=>Math.max(0,n-1))}><Icon name="back"/></button><span>{t("Страница {current} из {total}",{current:data.page+1,total:Math.max(1,data.totalPages)})}</span><button className="secondary" aria-label={t("Следующая страница")} disabled={!data.hasNext} onClick={()=>setPage(n=>n+1)}><Icon name="next"/></button></div></>:<div className="empty"><Icon name="list"/><h2>{t("Заказов нет")}</h2><p>{t("Попробуйте другой фильтр или создайте новый заказ.")}</p></div>}
      </div>}
      {view==="admin"&&user.role==="ADMIN"&&<AdminPanel token={session.accessToken} currentUser={user} onBack={goHome} onBusy={setFormBusy} onFailure={onFailure}/>}
      {view==="create"&&<CreateForm token={session.accessToken} onDirty={setDirty} onBusy={setFormBusy} onFailure={onFailure} onCreated={o=>{setToast("Заказ создан");setFilter("ALL");setPage(0);setRevision(n=>n+1);open(o,"list");}}/>}
      {view==="search"&&<div className="screen"><h1>{t("Найти заказ")}</h1><form className="panel stack" onSubmit={e=>{e.preventDefault();void find();}}><label>{t("ID заказа")}<input inputMode="numeric" maxLength={5} value={searchId} onChange={e=>setSearchId(e.target.value)} placeholder="12345"/></label><button disabled={searchBusy} className="primary" type="submit"><Icon name="search"/>{t(searchBusy?"Поиск…":"Найти")}</button>{searchError&&<p className="error" role="alert">{localizedError(searchError)}</p>}</form></div>}
      {view==="detail"&&order&&<OrderDetail key={order.orderId} token={session.accessToken} user={user} order={order} onFailure={onFailure} onDirty={setDirty} onBusy={setFormBusy} onBack={()=>{setDirty(false);setView(backView);}} onUpdate={o=>{setOrder(o);setRevision(n=>n+1);setToast("Изменения сохранены");}} onDeleted={()=>{setOrder(null);setView("list");setRevision(n=>n+1);setToast("Заказ удалён");}}/>}
    </main>
    {toast&&<div className="toast" role="status"><Icon name="check"/>{t(toast)}</div>}
    <nav className="bottom-nav" aria-label={t("Основное меню")}>{([{view:"list",label:"Заказы",icon:"list"},{view:"create",label:"Создать",icon:"plus"},{view:"search",label:"Найти",icon:"search"}] as const).map(item=><button key={item.view} disabled={formBusy||searchBusy} aria-current={selectedView===item.view?"page":undefined} className={selectedView===item.view?"nav-active":""} onClick={()=>navigate(item.view)}><Icon name={item.icon}/><span>{t(item.label)}</span></button>)}</nav>
  </div>;
}
