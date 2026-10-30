import {
  Client
}
from './vendor/stomp/index.js';
import {
  request, refreshCsrf
}
from './api.js';
/** Subscribe first, then merge from a committed snapshot watermark. Gaps force a refetch. */
export class LiveFeed {
  constructor(snapshot, measurement, status, expired){
    this.snapshot=snapshot;
    this.measurement=measurement;
    this.status=status;
    this.expired=expired;
    this.queuedRefresh=false;
    this.last=0n;
    this.buffer=[];
    this.ready=false;
    this.refreshing=false;
    this.closed=false;
  }
  async start(){
    const csrf=await refreshCsrf();
    this.client=new Client({
      brokerURL:(location.protocol==='https:'?'wss:':'ws:')+'//'+location.host+'/ws', connectHeaders:{
        [csrf.headerName]:csrf.token
      }, reconnectDelay:3000, maxReconnectDelay:30000, heartbeatIncoming:10000, heartbeatOutgoing:10000, debug:()=>{
      }
    });
    this.client.beforeConnect=async()=>{
      try {
        await request('/auth/me');
        const token=await refreshCsrf();
        this.client.connectHeaders={ [token.headerName]:token.token };
        this.ready=false;
        this.buffer=[];
      } catch(error) {
        if(error.status===401) { this.stop(); this.expired?.(); }
        else this.status('Backend unavailable; reconnecting');
      }
    };
    this.client.onConnect=()=>{
      this.status('Connected');
      for(const topic of ['measurements', 'status', 'alerts'])this.client.subscribe('/topic/sections/1/'+topic, frame=>this.receive(JSON.parse(frame.body)));
      this.refetch();
    };
    this.client.onWebSocketClose=()=>{
      if(!this.closed)this.status('Reconnecting — last values may be stale');
      this.ready=false;
    };
    this.client.onStompError=()=>{
      this.status('Live connection denied; check session');
    };
    this.client.activate();
  }
  async refetch(){
    if(this.closed)return;
    if(this.refreshing){this.queuedRefresh=true;return;}
    this.refreshing=true;
    this.ready=false;
    try{
      const snapshot=await request('/pipeline-sections/1/overview');
      this.last=BigInt(snapshot.eventId);
      this.snapshot(snapshot);
      this.ready=true;
      const buffered=this.buffer;
      this.buffer=[];
      for(const event of buffered)this.receive(event);
    }
    catch(error){
      if(error.status===401){this.stop();this.expired?.();}
      else this.status(error.message);
    }
    finally{
      this.refreshing=false;
      if(this.queuedRefresh&&!this.closed){this.queuedRefresh=false;this.refetch();}
    }
  }
  receive(event){
    if(this.closed)return;
    if(!this.ready){
      if(this.buffer.length<500)this.buffer.push(event);
      else this.refetch();
      return;
    }
    const id=BigInt(event.eventId);
    if(id<=this.last)return;
    if(id!==this.last+1n){
      this.refetch();
      return;
    }
    this.last=id;
    if(event.eventType==='MEASUREMENT')this.measurement(event.payload);
    if(event.eventType==='STATUS')this.snapshot(event.payload);
  }
  stop(){
    this.closed=true;
    this.client?.deactivate();
  }
}
