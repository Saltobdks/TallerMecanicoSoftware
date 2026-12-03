import React from 'react';
import {Building2, Users, LogOut, LayoutDashboard, Wrench, CarFront, ClipboardList} from 'lucide-react';
import {requireSession,signOut} from './session';
import './app-shell.css';
export default function AppShell({active,children}){
 const session=requireSession(); if(!session)return null;
 const isWorkshopOperator=['SUPERADMIN','ADMINISTRADOR','GERENTE'].includes(session.role), isTechnician=session.role==='MECANICO';
 return <div className="app-shell"><aside className="app-sidebar"><a className="app-brand" href="/dashboard.html"><Wrench/>A todo <span>gas</span></a><div className="session-user"><b>{session.email}</b><span>{session.role}</span></div><nav><a className={active==='dashboard'?'active':''} href="/dashboard.html"><LayoutDashboard/>Inicio</a>{isWorkshopOperator&&<a className={active==='workshops'?'active':''} href="/workshop.html"><Building2/>Talleres</a>}{!isTechnician&&<a className={active==='customers'?'active':''} href="/customer.html"><Users/>Clientes</a>}{!isTechnician&&<a className={active==='vehicles'?'active':''} href="/vehicle.html"><CarFront/>Vehículos</a>}<a className={active==='orders'?'active':''} href="/orders.html"><ClipboardList/>Órdenes</a></nav><button onClick={signOut}><LogOut/>Cerrar sesión</button></aside><div className="app-content">{children}</div></div>;
}
