const LOGIN='/';
function payload(token){try{return JSON.parse(atob(token.split('.')[1].replace(/-/g,'+').replace(/_/g,'/')));}catch{return null;}}
export function currentSession(){const token=localStorage.getItem('token');const claims=token&&payload(token);if(!claims||!claims.exp||claims.exp*1000<=Date.now()){localStorage.removeItem('token');return null;}return {token,email:claims.sub,role:claims.role||'USUARIO'};}
export function requireSession(){const session=currentSession();if(!session){location.replace(LOGIN);return null;}return session;}
export function signOut(){localStorage.removeItem('token');location.replace(LOGIN);}
