import {useEffect,useMemo,useState} from "react";
import type {AccessUser,AccessDirectory,Role,User} from "../api/types";
import {roleNames} from "../api/types";
import {listAccessUsers,addAccessUser,changeAccessRole,removeAccessUser,setDefaultExecutor,errorMessage} from "../api/client";
import Icon from "./Icon";
import {useI18n} from "../i18n/LanguageProvider";

const roles:Role[]=["USER","EXECUTOR","ADMIN"];
const eligible=(user:AccessUser)=>user.registered&&user.profileActive&&(user.role==="EXECUTOR"||user.role==="ADMIN");
function RoleSelect({value,onChange,disabled,label}:{value:Role;onChange:(role:Role)=>void;disabled?:boolean;label:string}){
  const {t}=useI18n();
  return <select value={value} aria-label={label} disabled={disabled} onChange={event=>onChange(event.target.value as Role)}>
    {roles.map(role=><option key={role} value={role}>{t(roleNames[role])}</option>)}
  </select>;
}
function UserRow({user,currentId,defaultId,busy,onRole,onRemove,onDefault}:{
  user:AccessUser;currentId:string;defaultId:string|null;busy:boolean;
  onRole:(id:string,role:Role)=>void;onRemove:(id:string)=>void;onDefault:(id:string)=>void;
}){
  const {t}=useI18n();
  const [role,setRole]=useState(user.role);
  useEffect(()=>setRole(user.role),[user.role]);
  const self=user.telegramId===currentId, isDefault=user.telegramId===defaultId;
  const name=[user.firstName,user.lastName].filter(Boolean).join(" ")||t("Пользователь");
  return <article className="panel admin-user">
    <div className="admin-user-heading">
      <span className="avatar" aria-hidden="true">{user.firstName?.slice(0,1).toUpperCase()||"#"}</span>
      <div className="admin-user-info">
        <strong>{name}{self&&<span className="admin-self"> · {t("Вы")}</span>}</strong>
        <small>Telegram ID: {user.telegramId}{user.username? " · @"+user.username:""}</small>
      </div>
      <span className={"admin-role admin-role-"+user.role.toLowerCase()}>{t(roleNames[user.role])}</span>
    </div>
    <div className="admin-user-status">
      {isDefault&&<span className="badge in_progress">{t("По умолчанию")}</span>}
      <small>{t(!user.registered?"Ещё не входил в приложение":user.profileActive?"Доступ разрешён":"Профиль заблокирован")}</small>
    </div>
    <div className="admin-user-controls">
      <label>{t("Роль")}<RoleSelect label={t("Роль пользователя {id}",{id:user.telegramId})} value={role} onChange={setRole} disabled={busy||self}/></label>
      <button type="button" className="secondary" disabled={busy||self||role===user.role}
        onClick={()=>onRole(user.telegramId,role)}>{t("Сохранить")}</button>
    </div>
    <div className="admin-user-actions">
      {!isDefault&&eligible(user)&&<button className="text-button" type="button" disabled={busy} onClick={()=>onDefault(user.telegramId)}>{t("Исполнитель по умолчанию")}</button>}
      {!self&&<button className="danger-link" type="button" disabled={busy}
        onClick={()=>onRemove(user.telegramId)}><Icon name="trash"/>{t("Удалить доступ")}</button>}
    </div>
  </article>;
}

export default function AdminPanel({token,currentUser,onBack,onBusy,onFailure}:{
  token:string;currentUser:User;onBack:()=>void;onBusy:(busy:boolean)=>void;onFailure:(e:unknown)=>boolean;
}){
  const {t,error:localizedError}=useI18n();
  const [directory,setDirectory]=useState<AccessDirectory|null>(null),[revision,setRevision]=useState(0);
  const [loading,setLoading]=useState(true),[busy,setBusy]=useState(false);
  const [id,setId]=useState(""),[role,setRole]=useState<Role>("USER"),[query,setQuery]=useState("");
  const [error,setError]=useState(""),[notice,setNotice]=useState("");
  const currentId=String(currentUser.telegramId);
  useEffect(()=>{
    const controller=new AbortController();
    setLoading(true);setError("");
    listAccessUsers(token,controller.signal).then(result=>{
      if(!controller.signal.aborted)setDirectory(result);
    }).catch(e=>{
      if(!controller.signal.aborted&&!onFailure(e)){setError(errorMessage(e));setDirectory(null);}
    }).finally(()=>{if(!controller.signal.aborted)setLoading(false);});
    return ()=>controller.abort();
  },[token,revision,onFailure]);
  useEffect(()=>{onBusy(busy);return ()=>onBusy(false);},[busy,onBusy]);
  async function run(action:()=>Promise<void>,success:string){
    if(busy||loading)return;
    setBusy(true);setError("");setNotice("");
    try{await action();setNotice(success);setRevision(n=>n+1);}
    catch(e){if(!onFailure(e))setError(errorMessage(e));}
    finally{setBusy(false);}
  }
  const filtered=useMemo(()=>{
    const needle=query.trim().toLocaleLowerCase();
    return (directory?.users??[]).filter(u=>!needle||[u.telegramId,u.firstName,u.lastName,u.username,roleNames[u.role],t(roleNames[u.role])].filter(Boolean).join(" ").toLocaleLowerCase().includes(needle));
  },[directory,query,t]);
  return <div className="screen admin-screen">
    <button className="text-button back-link" type="button" onClick={onBack} disabled={busy}><Icon name="back"/>{t("В главное меню")}</button>
    <div className="section-row"><div><h1>{t("Админ-панель")}</h1><p className="muted">{t("Управление доступом пользователей")}</p></div>
      <button className="icon-button refresh" aria-label={t("Обновить пользователей")} disabled={busy||loading} onClick={()=>setRevision(n=>n+1)}><Icon name="refresh"/></button>
    </div>
    <form className="panel stack" onSubmit={e=>{
      e.preventDefault();
      const telegramId=id.trim();
      if(!/^[1-9]\d{0,15}$/.test(telegramId)||BigInt(telegramId)>4503599627370495n){setError("Введите корректный Telegram ID.");return;}
      void run(async()=>{await addAccessUser(token,telegramId,role);setId("");setRole("USER");},"Пользователь добавлен");
    }}>
      <h2>{t("Добавить пользователя")}</h2>
      <label>Telegram ID<input inputMode="numeric" type="text" autoComplete="off" maxLength={16} value={id}
        onChange={e=>setId(e.target.value)} placeholder="123456789" required disabled={busy||loading||!directory}/></label>
      <label>{t("Роль")}<RoleSelect label="Роль нового пользователя" value={role} onChange={setRole} disabled={busy||loading||!directory}/></label>
      <button className="primary" disabled={busy||loading||!directory}><Icon name="plus"/>{t("Добавить пользователя")}</button>
    </form>
    {error&&<p className="error" role="alert">{localizedError(error)}</p>}
    {notice&&<p className="inline-info" role="status"><Icon name="check"/>{t(notice)}</p>}
    {loading&&<div className="empty" role="status"><div className="spinner"/>{t("Загрузка пользователей…")}</div>}
    {directory&&<>
      <section className="panel admin-directory-summary">
        <div><small>{t("Пользователи")}</small><strong>{directory.users.length}</strong></div>
        <div><small>{t("Администраторы")}</small><strong>{directory.users.filter(u=>u.role==="ADMIN").length}</strong></div>
        <div><small>{t("Исполнитель по умолчанию")}</small><strong>{directory.defaultExecutorId??t("Не назначен")}</strong>
          <small>{t("Без активного назначенного исполнителя новые заказы получает администратор.")}</small>
          {directory.defaultExecutorId&&<button className="secondary" type="button" disabled={busy||loading}
            onClick={()=>{if(window.confirm(t("Снять назначение исполнителя по умолчанию? Новые заказы будет получать администратор.")))void run(()=>setDefaultExecutor(token,""),"Назначение снято");}}>{t("Снять назначение")}</button>}
        </div>
      </section>
      <div className="section-row"><h2>{t("Пользователи")}</h2><span className="muted">{t("{current} из {total}",{current:filtered.length,total:directory.users.length})}</span></div>
      <label className="admin-search"><span>{t("Поиск")}</span><input value={query} onChange={e=>setQuery(e.target.value)} placeholder={t("Telegram ID, имя или роль")}/></label>
      {!filtered.length?<div className="empty">{t("Пользователи не найдены")}</div>:<div className="admin-user-list">{filtered.map(u=>
        <UserRow key={u.telegramId} user={u} currentId={currentId} defaultId={directory.defaultExecutorId??null} busy={busy||loading}
          onRole={(id,role)=>void run(()=>changeAccessRole(token,id,role),"Роль изменена")}
          onRemove={id=>{if(window.confirm(t("Удалить доступ пользователя {id}? Заказы будут сохранены.",{id})))void run(()=>removeAccessUser(token,id),"Доступ удалён");}}
          onDefault={id=>{if(window.confirm(t("Назначить пользователя {id} исполнителем по умолчанию для новых заказов?",{id})))void run(()=>setDefaultExecutor(token,id),"Исполнитель обновлён");}}/>
      )}</div>}
    </>}
  </div>;
}
