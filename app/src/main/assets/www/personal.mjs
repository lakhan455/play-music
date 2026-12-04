export function moveItem(items,from,to){const out=[...items];if(!Number.isInteger(from)||!Number.isInteger(to)||from<0||to<0||from>=out.length||to>=out.length)return out;out.splice(to,0,out.splice(from,1)[0]);return out;}
export function removeItems(items,indices){const selected=new Set(indices);return items.filter((_,i)=>!selected.has(i));}
export function cleanCover(value){if(value==null||value==='')return null;if(typeof value!=='string'||value.length>180000||!/^data:image\/(jpeg|png|webp);base64,[A-Za-z0-9+/]+={0,2}$/.test(value))throw Error('Invalid playlist cover. Choose a smaller JPG, PNG or WebP.');return value;}
export function sortedCollection(items,sort){return sort==='name'?[...items].sort((a,b)=>(a.name||a.title||'').localeCompare(b.name||b.title||'')):[...items];}
