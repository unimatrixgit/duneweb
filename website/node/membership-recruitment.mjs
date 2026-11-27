// Shared request/decision transaction builder. Domain adapters retain their
// authority lock, membership storage and current capacity guard.
const sources=Object.freeze({clan:{requests:'site_clan_requests',column:'clan_id'},company:{requests:'site_company_requests',column:'company_id'}});
export class MembershipError extends Error{constructor(message,status=409){super(message);this.status=status;}}
export function changed(statement){return{async run(connection){const result=await statement.run(connection);if(result.meta.changes!==1)throw new MembershipError('The membership record changed. Refresh first.');return result;}};}
export async function membershipRequest({db,kind,user,record,body,now,hasMembership,lock,audit,integration}){
 const source=sources[kind];if(!source)throw TypeError('Unknown membership domain');
 if(hasMembership)throw new MembershipError('You already belong to a '+kind+'.');
 const pending=await db.prepare(`SELECT COUNT(*) AS total FROM ${source.requests} WHERE user_id=? AND status='pending'`).bind(user.id).first();if(Number(pending.total)>=10)throw new MembershipError('Withdraw an existing request before applying to another '+kind+'.',429);
 const prior=await db.prepare(`SELECT status FROM ${source.requests} WHERE ${source.column}=? AND user_id=?`).bind(record.id,user.id).first();if(prior?.status==='pending')throw new MembershipError('Your join request is already pending.');
 if(body.jarvisListingId&&!integration)throw new MembershipError('The recruitment register is unavailable.',503);
 const attachment=await integration?.request({user,record,body,now})||[];
 return [lock(),db.prepare(`INSERT INTO ${source.requests}(${source.column},user_id,status,created_at,updated_at) VALUES(?,?,'pending',?,?) ON CONFLICT(${source.column},user_id) DO UPDATE SET status='pending',updated_at=excluded.updated_at,decided_by=NULL`).bind(record.id,user.id,now,now),...attachment,audit({})];
}
export async function membershipReview({db,kind,user,record,body,now,canReview,lock,audit,integration,access,accept}){
 const source=sources[kind];if(!source)throw TypeError('Unknown membership domain');
 if(!canReview)throw new MembershipError('Only this '+kind+'’s management can review requests.',403);
 if(!['accept','decline'].includes(body.decision)||typeof body.target!=='string')throw new MembershipError('Choose a pending request and decision.',400);
 const target=await db.prepare(`SELECT r.user_id,a.id,a.username,a.role FROM ${source.requests} r JOIN site_accounts a ON a.id=r.user_id WHERE r.${source.column}=? AND a.username=? AND r.status='pending'`).bind(record.id,body.target).first();if(!target)throw new MembershipError('Pending request not found.',404);
 const statements=[lock(),changed(db.prepare(`UPDATE ${source.requests} SET status=?,updated_at=?,decided_by=? WHERE ${source.column}=? AND user_id=? AND status='pending'`).bind(body.decision==='accept'?'accepted':'declined',now,user.id,record.id,target.user_id))];
 if(body.decision==='accept'){
  const link=await db.prepare('SELECT minecraft_uuid FROM site_game_links WHERE user_id=?').bind(target.user_id).first();if(!link)throw new MembershipError('The applicant must link Minecraft before acceptance.');
  if(!(await access(target)).nodes.includes('web.menu.game'))throw new MembershipError('The applicant no longer has game account access.');
  statements.push(...await accept({target,link}));
 }
 statements.push(...await integration?.review({record,target,decision:body.decision,now})||[],audit({target:body.target,decision:body.decision}));return statements;
}
