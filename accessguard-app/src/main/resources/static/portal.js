'use strict';
const page = document.querySelector('main').dataset.page;
const records = document.querySelector('#records');
const form = document.querySelector('#operation');
const feedback = document.querySelector('#feedback');
const csrf = document.querySelector('meta[name=csrf]').content;
const listings = {profile:'/api/profile',directory:'/api/users',permissions:'/api/permissions',
    requests:'/api/requests',approve:'/api/approvals',reject:'/api/approvals',audit:'/api/audit'};
const fields = {
    create:{username:null,name:null,password:null,department:['Operations','Research']},
    edit:{username:null,name:null,enabled:['true','false']},
    delete:{username:null},
    roles:{username:null,role:['Employee','Manager']},
    permissions:{role:['Employee','Manager'],permission:['REPORT_EXPORT','PROJECT_DATA'],allowed:['true','false']},
    request:{permission:['REPORT_EXPORT','PROJECT_DATA']},
    approve:{request:null},
    reject:{request:null}
};
const labels = {request:'Request ID',allowed:'Grant to role',name:'Display name'};
function render(data) {
    const rows = Array.isArray(data) ? data : [data];
    if (!rows.length) {
        records.textContent = 'No records found.';
        return;
    }
    const table = document.createElement('table');
    const keys = Object.keys(rows[0]);
    const head = table.createTHead().insertRow();
    for (const key of keys) {
        const cell = document.createElement('th');
        cell.scope = 'col';
        cell.textContent = key.toLowerCase().replaceAll('_',' ');
        head.append(cell);
    }
    const body = table.createTBody();
    for (const row of rows) {
        const tr = body.insertRow();
        for (const key of keys) tr.insertCell().textContent = row[key] ?? '—';
    }
    records.replaceChildren(table);
}
async function refresh() {
    if (!listings[page]) return;
    const response = await fetch(listings[page]);
    if (response.ok) render(await response.json());
    else feedback.textContent = 'Unable to load records (HTTP ' + response.status + ').';
}
if (fields[page]) {
    form.hidden = false;
    for (const [name, options] of Object.entries(fields[page])) {
        const label = document.createElement('label');
        label.textContent = labels[name] || name;
        const control = document.createElement(options ? 'select' : 'input');
        if (options) for (const option of options) control.add(new Option(option, option));
        if (name === 'password') {
            control.type = 'password';
            control.autocomplete = 'new-password';
        }
        control.name = name;
        control.required = true;
        label.append(control);
        form.append(label);
    }
    const button = document.createElement('button');
    button.textContent = {create:'Create user',edit:'Save user',delete:'Delete user',roles:'Assign role',
        permissions:'Save permission',request:'Submit request',approve:'Approve request',reject:'Reject request'}[page];
    form.append(button);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const data = Object.fromEntries(new FormData(form));
        const user = '/api/users/' + encodeURIComponent(data.username ?? '');
        const operation = {
            create:['POST','/api/users'],edit:['PUT',user],delete:['DELETE',user],roles:['PUT',user+'/role'],
            permissions:['PUT','/api/permissions/'+data.role+'/'+data.permission],request:['POST','/api/requests'],
            approve:['POST','/api/requests/'+encodeURIComponent(data.request)+'/decision'],
            reject:['POST','/api/requests/'+encodeURIComponent(data.request)+'/decision']
        }[page];
        if (page === 'approve' || page === 'reject') data.status = page === 'approve' ? 'Approved' : 'Rejected';
        button.disabled = true;
        try {
            const response = await fetch(operation[1], {method:operation[0],
                headers:{'Content-Type':'application/json','X-CSRF-TOKEN':csrf},
                body:operation[0] === 'DELETE' ? undefined : JSON.stringify(data)});
            feedback.textContent = response.ok ? 'Saved successfully.' : 'Request failed (HTTP ' + response.status + ').';
            if (response.ok) {
                form.reset();
                await refresh();
            }
        } catch {
            feedback.textContent = 'The server could not be reached.';
        } finally {
            button.disabled = false;
        }
    });
}
refresh().catch(() => { feedback.textContent = 'The server could not be reached.'; });
