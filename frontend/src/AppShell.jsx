import React from 'react';
import {Building2, Users, LogOut, LayoutDashboard, Wrench, CarFront} from 'lucide-react';
import {requireSession,signOut} from './session';
import './app-shell.css';
export default function AppShell({active,children}){
 const session=requireSession(); if(!session)return null;
 const isWorkshopOperator=['SUPERADMIN','ADMINISTRADOR','GERENTE'].includes(session.role);
 return <div className="app-shell"><aside className="app-sidebar"><a className="app-brand" href="/dashboard.html"><Wrench/>Motor<span>Flow</span></a><div className="session-user"><b>{session.email}</b><span>{session.role}</span></div><nav><a className={active==='dashboard'?'active':''} href="/dashboard.html"><LayoutDashboard/>Inicio</a>{isWorkshopOperator&&<a className={active==='workshops'?'active':''} href="/workshop.html"><Building2/>Talleres</a>}<a className={active==='customers'?'active':''} href="/customer.html"><Users/>Clientes</a><a className={active==='vehicles'?'active':''} href="/vehicle.html"><CarFront/>Vehículos</a></nav><button onClick={signOut}><LogOut/>Cerrar sesión</button></aside><div className="app-content">{children}</div></div>;
}
