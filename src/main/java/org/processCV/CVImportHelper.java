package org.processCV;

import java.util.LinkedHashMap;
import java.util.Map;

import org.baraza.DB.BDB;
import org.baraza.DB.BQuery;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class CVImportHelper {

    public static boolean saveForLoggedInUser(BDB db, String orgId, String entityId, JSONObject cv) {
        if (db == null || entityId == null || entityId.equals("-1")) return false;
        try {
            JSONObject info = cv.optJSONObject("personal_info");
            String phone = (info != null) ? info.optString("phone", "") : "";

            Map<String, String> mPersonal = new LinkedHashMap<>();
            if (!phone.isEmpty()) mPersonal.put("applicant_phone", phone);
            mPersonal.put("cv_data", cv.toString());
            String updateCols = phone.isEmpty() ? "cv_data = ?" : "applicant_phone = ?, cv_data = ?";
            String updSql = "UPDATE applicants SET " + updateCols + " WHERE entity_id = ?::integer";
            db.saveRecWithWhere(updSql, mPersonal, entityId);

            saveEducationAndEmployment(db, orgId, entityId, cv);
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static void saveForNewUser(BDB db, String email, JSONObject cv) {
        if (db == null || email == null || email.isEmpty()) return;
        try {
            JSONObject info = cv.optJSONObject("personal_info");
            String phone = (info != null) ? info.optString("phone", "") : "";

            Map<String, String> m = new LinkedHashMap<>();
            if (!phone.isEmpty()) m.put("applicant_phone", phone);
            m.put("cv_data", cv.toString());

            String updateCols = phone.isEmpty() ? "cv_data = ?" : "applicant_phone = ?, cv_data = ?";
            String sql = "UPDATE applicants SET " + updateCols + " WHERE applicant_email = ?";
            db.saveRecWithWhere(sql, m, email);

            String entityId = null;
            try (PreparedStatement idPs = db.getDB().prepareStatement(
                    "SELECT entity_id FROM applicants WHERE applicant_email = ?")) {
                idPs.setString(1, email);
                try (ResultSet idRs = idPs.executeQuery()) {
                    if (idRs.next()) entityId = idRs.getString("entity_id");
                }
            }
            if (entityId != null) {
                saveEducationAndEmployment(db, "0", entityId, cv);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static Set<String> existingKeys(BDB db, String sql, int entityId) throws SQLException {
        Set<String> keys = new HashSet<>();
        try (PreparedStatement q = db.getDB().prepareStatement(sql)) {
            q.setInt(1, entityId);
            try (ResultSet rs = q.executeQuery()) {
                while (rs.next()) keys.add(rs.getString(1));
            }
        }
        return keys;
    }

    private static void saveEducationAndEmployment(BDB db, String orgId, String entityId, JSONObject cv) throws SQLException {
        int eid = Integer.parseInt(entityId);

        Set<String> haveEdu = existingKeys(db,
            "SELECT lower(trim(name_of_school)) || '|' || lower(trim(coalesce(examination_taken,''))) FROM education WHERE entity_id = ?", eid);
        JSONArray education = cv.optJSONArray("education");
        if (education != null) {
            for (int i = 0; i < education.length(); i++) {
                JSONObject e = education.getJSONObject(i);
                String school = e.optString("institution", "");
                if (school.isEmpty()) continue;
                String dateFrom = e.optString("edu-from", "");
                String dateTo = e.optString("edu-to", "");
                if (dateFrom.isEmpty()) dateFrom = dateTo;
                if (dateFrom.isEmpty()) continue;

                String cert = e.optString("certification", "");
                String key = school.trim().toLowerCase() + "|" + cert.trim().toLowerCase();
                if (haveEdu.contains(key)) continue;

                Map<String, String> m = new LinkedHashMap<>();
                m.put("org_id", orgId);
                m.put("entity_id", entityId);
                m.put("education_class_id", e.optString("edu-level", "8"));
                m.put("name_of_school", school);
                m.put("date_from", dateFrom);
                m.put("date_to", dateTo);
                m.put("examination_taken", cert);
                db.saveRec("INSERT INTO education (org_id, entity_id, education_class_id, name_of_school, date_from, date_to, examination_taken) VALUES (?,?,?,?,?,?,?)", m);
                haveEdu.add(key);
            }
        }

        Set<String> haveEmp = existingKeys(db,
            "SELECT lower(trim(coalesce(employers_name,''))) || '|' || lower(trim(coalesce(position_held,''))) FROM employment WHERE entity_id = ?", eid);
        JSONArray experience = cv.optJSONArray("experience");
        if (experience != null) {
            for (int i = 0; i < experience.length(); i++) {
                JSONObject exp = experience.getJSONObject(i);
                String role = exp.optString("role", "");
                String description = exp.optString("description", "");
                if (role.isEmpty() && description.isEmpty()) continue;

                String employer = exp.optString("employer", "");
                String key = employer.trim().toLowerCase() + "|" + role.trim().toLowerCase();
                if (haveEmp.contains(key)) continue;

                Map<String, String> m = new LinkedHashMap<>();
                m.put("org_id", orgId);
                m.put("entity_id", entityId);
                m.put("date_from", toIsoDateOrEmpty(exp.optString("dates", "")));
                m.put("date_to", "");
                m.put("employers_name", employer);
                m.put("position_held", role);
                m.put("details", description);
                db.saveRec("INSERT INTO employment (org_id, entity_id, date_from, date_to, employers_name, position_held, details) VALUES (?,?,?,?,?,?,?)", m);
                haveEmp.add(key);
            }
        }

        Set<String> haveSkills = existingKeys(db,
            "SELECT lower(trim(coalesce(state_skill,''))) FROM skills WHERE entity_id = ?", eid);
        JSONArray skills = cv.optJSONArray("skills");
        if (skills != null) {
            for (int i = 0; i < skills.length(); i++) {
                Object s = skills.get(i);
                boolean isObj = s instanceof JSONObject;
                String skillName = isObj ? ((JSONObject) s).optString("skill", "") : String.valueOf(s);
                String category = isObj ? ((JSONObject) s).optString("category", "") : "";
                if (skillName == null || skillName.trim().isEmpty()) continue;

                String key = skillName.trim().toLowerCase();
                if (haveSkills.contains(key)) continue;

                Map<String, String> m = new LinkedHashMap<>();
                m.put("org_id", orgId);
                m.put("entity_id", entityId);
                m.put("state_skill", skillName.trim());
                m.put("details", category);
                db.saveRec("INSERT INTO skills (org_id, entity_id, state_skill, details) VALUES (?,?,?,?)", m);
                haveSkills.add(key);
            }
        }

        Set<String> haveProj = existingKeys(db,
            "SELECT lower(trim(coalesce(cv_project_name,''))) FROM cv_projects WHERE entity_id = ?", eid);
        JSONArray projects = cv.optJSONArray("projects");
        if (projects != null) {
            for (int i = 0; i < projects.length(); i++) {
                JSONObject p = projects.getJSONObject(i);
                String name = p.optString("name", "");
                String description = p.optString("description", "");
                if (name.isEmpty() && description.isEmpty()) continue;

                String key = name.trim().toLowerCase();
                if (!key.isEmpty() && haveProj.contains(key)) continue;

                Map<String, String> m = new LinkedHashMap<>();
                m.put("org_id", orgId);
                m.put("entity_id", entityId);
                m.put("cv_project_name", name);
                m.put("cv_project_date", "");
                m.put("details", description);
                db.saveRec("INSERT INTO cv_projects (org_id, entity_id, cv_project_name, cv_project_date, details) VALUES (?,?,?,?,?)", m);
                if (!key.isEmpty()) haveProj.add(key);
            }
        }

        Set<String> haveRef = new HashSet<>();
        try (PreparedStatement q = db.getDB().prepareStatement(
                "SELECT lower(trim(coalesce(address_name,''))) || '|' || lower(trim(coalesce(email,''))) " +
                "FROM address WHERE table_id = ? AND table_name = 'referees'")) {
            q.setInt(1, eid);
            try (ResultSet rs = q.executeQuery()) {
                while (rs.next()) haveRef.add(rs.getString(1));
            }
        }
        JSONArray references = cv.optJSONArray("references");
        if (references != null) {
            for (int i = 0; i < references.length(); i++) {
                JSONObject r = references.getJSONObject(i);
                String name = r.optString("name", "");
                if (name.isEmpty()) continue;

                String email = r.optString("email", "");
                String key = name.trim().toLowerCase() + "|" + email.trim().toLowerCase();
                if (haveRef.contains(key)) continue;

                Map<String, String> m = new LinkedHashMap<>();
                m.put("org_id", orgId);
                m.put("table_id", entityId);
                m.put("table_name", "referees");
                m.put("address_name", name);
                m.put("company_name", r.optString("organization", ""));
                m.put("position_held", r.optString("role", ""));
                m.put("phone_number", r.optString("phone", ""));
                m.put("email", email);
                db.saveRec("INSERT INTO address (org_id, table_id, table_name, address_name, company_name, position_held, phone_number, email) VALUES (?,?,?,?,?,?,?,?)", m);
                haveRef.add(key);
            }
        }
    }

    private static String toIsoDateOrEmpty(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "";
        try {
            java.time.LocalDate.parse(raw.trim());
            return raw.trim();
        } catch (Exception ex) {
            return "";
        }
    }
}