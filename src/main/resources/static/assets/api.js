let csrf;
export async function request(path, {
  method='GET', body, raw=false
}
={
}) {
  const headers={
  };
  if(method!=='GET') {
    if(!csrf) await refreshCsrf();
    headers[csrf.headerName]=csrf.token;
  }
  if(body!==undefined)headers['Content-Type']='application/json';
  const response=await fetch('/api/v1'+path, {
    method, headers, credentials:'same-origin', body:body===undefined?undefined:JSON.stringify(body)
  });
  if(!response.ok){
    let problem;
    try{
      problem=await response.json();
    }
    catch{
      problem={
        detail:'Server unavailable'
      };
    }
    const error=new Error(problem.detail||'Request failed');
    error.status=response.status;
    throw error;
  }
  if(response.status===204)return null;
  return raw?response.text():response.json();
}
export async function refreshCsrf(){
  csrf=await request('/auth/csrf');
  return csrf;
}
export function query(values){
  return new URLSearchParams(values).toString();
}
