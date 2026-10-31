export function el(tag, attrs={
}, ...children){
  const n=document.createElement(tag);
  for(const [key, value] of Object.entries(attrs)){
    if(key==='class')n.className=value;
    else if(key.startsWith('on'))n.addEventListener(key.slice(2), value);
    else if(value!==false&&value!=null)n.setAttribute(key, value===true?'':String(value));
  }
  for(const child of children.flat(Infinity)){
    if(child!=null)n.append(child instanceof Node?child:document.createTextNode(String(child)));
  }
  return n;
}
export function table(columns, rows){
  if(!rows.length)return el('p', {
    class:'empty'
  }, 'No records yet.');
  return el('div', {
    class:'table-wrap'
  }, el('table', {
  }, el('thead', {
  }, el('tr', {
  }, columns.map(c=>el('th', {
    scope:'col'
  }, c[0])))), el('tbody', {
  }, rows.map(row=>el('tr', {
  }, columns.map(c=>el('td', {
  }, typeof c[1]==='function'?c[1](row):row[c[1]]??'—')))))));
}
export const fmt=(value, digits=2)=>value==null?'—':Number(value).toLocaleString(undefined, {
  maximumFractionDigits:digits
});
export const stamp=value=>value?new Intl.DateTimeFormat('en-KE', {
  timeZone:'Africa/Nairobi', dateStyle:'medium', timeStyle:'medium'
}).format(new Date(value))+' EAT':'—';
export function field(label, name, {
  type='text', value='', options, required=true, ...attrs
}
={
}){
  let input;
  if(options){
    input=el('select', {
      name, required, ...attrs
    }, options.map(o=>el('option', {
      value:typeof o==='string'?o:o.value
    }, typeof o==='string'?o:o.label)));
    if(value)input.value=value;
  }
  else{
    input=el(type==='textarea'?'textarea':'input', {
      name, type:type==='textarea'?null:type, value:type==='textarea'?null:value, required, ...attrs
    });
    if(type==='textarea')input.value=value;
  }
  return el('label', {
  }, label, input);
}
export function form(fields, submit, label='Save'){
  const button=el('button', {
    type:'submit', class:'primary'
  }, label);
  const node=el('form', {
  }, el('div', {
    class:'form-grid'
  }, fields), button);
  node.addEventListener('submit', async event=>{
    event.preventDefault();
    button.disabled=true;
    try{
      await submit(new FormData(node));
    }
    finally{
      button.disabled=false;
    }
  });
  return node;
}
export function panel(title, ...content){
  return el('section', {
    class:'panel'
  }, el('h2', {
  }, title), ...content);
}
