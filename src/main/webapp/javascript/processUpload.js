function escapeHtml(value) {
    return String(value == null ? '' : value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

async function processCV() {
    const fileInput = document.getElementById('cvFile');
    const file = fileInput.files[0];

    if (!file) {
        alert('Please select a CV file.');
        return;
    }

    document.getElementById('logOutput').innerHTML = 'Processing started...\n';

    const formData = new FormData();
    formData.append('cvFile', file);
    const saveCheckbox = document.getElementById('saveToProfile');
    if (saveCheckbox && saveCheckbox.checked) {
        formData.append('save', 'true');
    }

    try {
        const response = await fetch('processCV', {
            method: 'POST',
            body: formData
        });

        const data = await response.json();

        if (data.logs) addLog(data.logs);

        if (data.error) {
            addLog('ERROR: ' + data.error);
            alert('Error: ' + data.error);
            return;
        }

        const result = data.data;

        // Notify if profile was updated from this CV
        if (result.cv_imported) {
            addLog('\n✓ Profile fields saved to your account from this CV.');
        }

        // CV Strength
        const strength = result.cv_strength;
        const scoreEl = document.getElementById('strengthScore');
        const categoriesEl = document.getElementById('strengthCategories');
        const recsEl = document.getElementById('strengthRecommendations');
        const obsEl = document.getElementById('strengthObservations');
        if (strength) {
            scoreEl.innerHTML = `<strong>${escapeHtml(strength.score)}% &middot; ${escapeHtml(strength.label)}</strong><br/>${escapeHtml(strength.summary)}`;

            categoriesEl.innerHTML = '';
            const categoryLabels = {
                personal_details: 'Personal details',
                address: 'Address',
                education: 'Education',
                employment_history: 'Employment history',
                skills: 'Skills',
                projects: 'Projects',
                certifications: 'Certifications',
                referees: 'Referees'
            };
            Object.entries(strength.categories || {}).forEach(([key, value]) => {
                const row = document.createElement('div');
                row.innerHTML = `${escapeHtml(categoryLabels[key] || key)}: ${escapeHtml(value)}%`;
                categoriesEl.appendChild(row);
            });

            recsEl.innerHTML = '<strong>What to add next</strong>';
            (strength.recommendations || []).forEach(rec => {
                const row = document.createElement('div');
                row.innerHTML = `[${escapeHtml(rec.category)}] ${escapeHtml(rec.message)} (${escapeHtml(rec.impact)})`;
                recsEl.appendChild(row);
            });

            if (strength.observations && strength.observations.length > 0) {
                obsEl.innerHTML = '<strong>Observations</strong>';
                strength.observations.forEach(obs => {
                    const row = document.createElement('div');
                    row.textContent = obs;
                    obsEl.appendChild(row);
                });
            } else {
                obsEl.innerHTML = '';
            }
        } else {
            scoreEl.innerHTML = '';
            categoriesEl.innerHTML = '';
            recsEl.innerHTML = '';
            obsEl.innerHTML = '';
        }

        // Personal Info
        const info = result.personal_info || {};
        document.getElementById('infoName').textContent = info.name || '—';
        document.getElementById('infoEmail').textContent = info.email || '—';
        document.getElementById('infoPhone').textContent = info.phone || '—';

        // Education
        const eduSection = document.getElementById('educationContent');
        eduSection.innerHTML = '';
        if (result.education && result.education.length > 0) {
            result.education.forEach((edu, idx) => {
                const div = document.createElement('div');
                const from = edu['edu-from'];
                const to = edu['edu-to'] || '—';
                const dateRange = from ? `${from} – ${to}` : to;
                div.innerHTML = `<div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                    <div><strong>${escapeHtml(edu.institution || edu.school || '—')}</strong><br/>
                         ${escapeHtml(edu.certification || edu.degree || '—')} (${escapeHtml(dateRange)})</div>
                    <button type="button" class="cv-add-btn" data-add="education" data-idx="${idx}">+ Add</button>
                </div>`;
                eduSection.appendChild(div);
                eduSection.appendChild(document.createElement('hr'));
            });
        } else {
            eduSection.textContent = 'No education found.';
        }

        function cvDateValue(v) {
            if (!v) return '';
            var months = { jan:1, feb:2, mar:3, apr:4, may:5, jun:6, jul:7, aug:8, sep:9, oct:10, nov:11, dec:12 };
            var m = String(v).match(/(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\s+(\d{4})/i);
            if (m) {
                var mm = String(months[m[1].toLowerCase()]).padStart(2, '0');
                return m[2] + '-' + mm + '-01';
            }
            var y = String(v).match(/(19|20)\d{2}/);
            return y ? y[0] + '-01-01' : '';
        }

        // Experience — Fix: render description when role/company absent
        const expSection = document.getElementById('experienceContent');
        expSection.innerHTML = '';
        if (result.experience && result.experience.length > 0) {
            result.experience.forEach((exp, idx) => {
                const div = document.createElement('div');
                const role = exp.role || exp.position || '';
                const employer = exp.employer || exp.company || '';
                const dates = exp.dates || '';
                const description = exp.description || '';

                let textHtml;
                if (role && employer) {
                    textHtml = `<strong>${escapeHtml(role)}</strong> at <em>${escapeHtml(employer)}</em><br/>${escapeHtml(dates)}`;
                } else if (role) {
                    const colonIdx = description.indexOf(':');
                    const descBody = colonIdx > 0 ? description.substring(colonIdx + 1).trim() : '';
                    textHtml = descBody
                        ? `<strong>${escapeHtml(role)}</strong><br/>${escapeHtml(descBody)}`
                        : `<strong>${escapeHtml(role)}</strong>`;
                } else {
                    textHtml = escapeHtml(description);
                }

                div.innerHTML = `<div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                    <div>${textHtml}</div>
                    <button type="button" class="cv-add-btn" data-add="employment" data-idx="${idx}">+ Add</button>
                </div>`;

                expSection.appendChild(div);
                expSection.appendChild(document.createElement('hr'));
            });
        } else {
            expSection.textContent = 'No experience found.';
        }

        // Skills — Fix: handle both string and {category, skill} object formats.
        const skillsSection = document.getElementById('skillsContent');
        skillsSection.innerHTML = '';
        if (result.skills && result.skills.length > 0) {
            const hasCategories = result.skills.some(s => typeof s === 'object' && s.category);

            function skillAddBtn(idx) {
                return `<button type="button" class="cv-add-btn" data-add="skill" data-idx="${idx}">+ Add</button>`;
            }

            if (hasCategories) {
                const groups = {}; // category -> [{name, idx}]
                result.skills.forEach((s, idx) => {
                    if (typeof s === 'object' && s.category) {
                        const cat = s.category.replace(/[^\x20-\x7E]/g, '').trim() || 'Other';
                        if (!groups[cat]) groups[cat] = [];
                        groups[cat].push({ name: s.skill, idx });
                    } else if (typeof s === 'string') {
                        if (!groups['Other']) groups['Other'] = [];
                        groups['Other'].push({ name: s, idx });
                    }
                });

                Object.entries(groups).forEach(([category, items]) => {
                    const catDiv = document.createElement('div');
                    catDiv.style.marginBottom = '8px';
                    const rowsHtml = items.map(it =>
                        `<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                            <span>${escapeHtml(it.name)}</span>${skillAddBtn(it.idx)}
                        </div>`).join('');
                    catDiv.innerHTML = `<strong>${escapeHtml(category)}:</strong>${rowsHtml}`;
                    skillsSection.appendChild(catDiv);
                });
            } else {
                const list = document.createElement('ul');
                result.skills.forEach((skill, idx) => {
                    const li = document.createElement('li');
                    const name = typeof skill === 'string' ? skill : (skill.skill || JSON.stringify(skill));
                    li.innerHTML = `<span style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                        <span>${escapeHtml(name)}</span>${skillAddBtn(idx)}
                    </span>`;
                    list.appendChild(li);
                });
                skillsSection.appendChild(list);
            }
        } else {
            skillsSection.textContent = 'No skills found.';
        }

        // Referees
        const refsSection = document.getElementById('refereesContent');
        refsSection.innerHTML = '';
        if (result.references && result.references.length > 0) {
            result.references.forEach((ref, idx) => {
                const div = document.createElement('div');
                div.innerHTML = `<div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                    <div><strong>${escapeHtml(ref.name || ref['referee-name'] || '—')}</strong><br/>
                         ${escapeHtml(ref.role || ref['referee-position'] || '—')}<br/>
                         ${escapeHtml(ref.organization || ref['referee-company'] || '—')}<br/>
                         ${escapeHtml(ref.contact || ref['referee-email'] || ref.phone || '')}</div>
                    <button type="button" class="cv-add-btn" data-add="referee" data-idx="${idx}">+ Add</button>
                </div>`;
                refsSection.appendChild(div);
                refsSection.appendChild(document.createElement('hr'));
            });
        } else {
            refsSection.textContent = 'No referees found.';
        }

        document.querySelectorAll('[data-add="employment"]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const exp = result.experience[Number(btn.dataset.idx)];
                const body = new URLSearchParams({
                    'employer': exp.employer || exp.company || '',
                    'position': exp.role || exp.position || '',
                    'emp-from': cvDateValue(exp.dates || ''),
                    'employmentDetails': exp.description || ''
                });
                btn.disabled = true;
                btn.textContent = 'Adding…';
                try {
                    const resp = await fetch('resume?fnct=addEmployment', { method: 'POST', body });
                    if (!resp.ok) throw new Error('Server rejected the request');
                    btn.textContent = 'Added ✓';
                } catch (e) {
                    btn.disabled = false;
                    btn.textContent = '+ Add';
                    alert('Could not add this entry: ' + e.message);
                }
            });
        });

        document.querySelectorAll('[data-add="education"]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const e = result.education[Number(btn.dataset.idx)];
                const body = new URLSearchParams({
                    'institution': e.institution || e.school || '',
                    'certification': e.certification || e.degree || '',
                    'edu-from': cvDateValue(e['edu-from'] || ''),
                    'educationDetails': e.raw || e.description || ''
                });
                btn.disabled = true; btn.textContent = 'Adding…';
                try {
                    const resp = await fetch('resume?fnct=addEducation', { method: 'POST', body });
                    if (!resp.ok) throw new Error('Server rejected the request');
                    btn.textContent = 'Added ✓';
                } catch (e2) {
                    btn.disabled = false; btn.textContent = '+ Add';
                    alert('Could not add this entry: ' + e2.message);
                }
            });
        });

        document.querySelectorAll('[data-add="skill"]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const s = result.skills[Number(btn.dataset.idx)];
                const skillName = (typeof s === 'object') ? (s.skill || '') : String(s);
                const category = (typeof s === 'object') ? (s.category || '') : '';
                const body = new URLSearchParams({ 'skill-name': skillName, 'skill-details': category });
                btn.disabled = true; btn.textContent = 'Adding…';
                try {
                    const resp = await fetch('resume?fnct=addSkill', { method: 'POST', body });
                    if (!resp.ok) throw new Error('Server rejected the request');
                    btn.textContent = 'Added ✓';
                } catch (e2) {
                    btn.disabled = false; btn.textContent = '+ Add';
                    alert('Could not add this entry: ' + e2.message);
                }
            });
        });

        document.querySelectorAll('[data-add="referee"]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const r = result.references[Number(btn.dataset.idx)];
                const body = new URLSearchParams({
                    'referee-name': r.name || r['referee-name'] || '',
                    'referee-company': r.organization || r['referee-company'] || '',
                    'referee-position': r.role || r['referee-position'] || '',
                    'referee-phone': r.phone || '',
                    'referee-email': r.contact || r['referee-email'] || ''
                });
                btn.disabled = true; btn.textContent = 'Adding…';
                try {
                    const resp = await fetch('resume?fnct=addReferee', { method: 'POST', body });
                    if (!resp.ok) throw new Error('Server rejected the request');
                    btn.textContent = 'Added ✓';
                } catch (e2) {
                    btn.disabled = false; btn.textContent = '+ Add';
                    alert('Could not add this entry: ' + e2.message);
                }
            });
        });

    } catch (err) {
        console.error(err);
        addLog('CLIENT ERROR: ' + err.message);
        alert('Failed to process CV: ' + err.message);
    }
}

function addLog(message) {
    const logOutput = document.getElementById('logOutput');
    logOutput.innerHTML += escapeHtml(message) + '\n';
    logOutput.scrollTop = logOutput.scrollHeight;
}