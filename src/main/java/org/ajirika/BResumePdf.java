package org.ajirika;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.ArrayList;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.baraza.DB.BDB;
import org.baraza.DB.BQuery;

@WebServlet("/resume/pdf")
public class BResumePdf extends HttpServlet {

	private BDB db = null;
	private final String orgId = "0";

	public void init(ServletConfig config) throws ServletException {
		super.init(config);
		db = new BDB("java:/comp/env/jdbc/database");
	}

	private String getLoggedInUserId(HttpServletRequest request) {
		try {
			String username = request.getUserPrincipal().getName();
			String sql = "SELECT entity_id FROM entitys WHERE user_name = '" + username + "'";
			BQuery rs = new BQuery(db, sql);
			if (rs.moveNext()) {
				return rs.getString("entity_id");
			}
			return "-1";
		} catch (Exception e) {
			e.printStackTrace();
			return "-1";
		}
	}

	public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		doGet(request, response);
	}

	public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (!db.isValid()) db.reconnect("java:/comp/env/jdbc/database");

		String userID = getLoggedInUserId(request);
		if (userID == null) userID = "-1";

		try {
			ResumeData data = fetchResumeData(userID);

			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			try (PDDocument doc = new PDDocument()) {
				PdfWriter writer = new PdfWriter(doc);
				writer.writeResume(data);
				doc.save(baos);
			}

			response.setContentType("application/pdf");
			response.setHeader("Content-Disposition", "attachment; filename=\"resume.pdf\"");
			response.setContentLength(baos.size());
			response.getOutputStream().write(baos.toByteArray());
			response.getOutputStream().flush();

		} catch (Exception e) {
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.setContentType("text/plain;charset=UTF-8");
			response.getWriter().println("Failed to generate resume PDF.");
		}
	}

	private ResumeData fetchResumeData(String userID) {
		ResumeData data = new ResumeData();
		String emailSql = "SELECT primary_email FROM entitys WHERE entity_id = " + userID;
		BQuery erq = new BQuery(db, emailSql);
		String applicantEmail = null;
		if (erq.moveNext()) {
			applicantEmail = erq.getString("primary_email");
		}
		erq.close();

		if (applicantEmail != null) {
			String appSql = "SELECT person_title, surname, first_name, applicant_email, applicant_phone, "
				+ "date_of_birth, gender, marital_status, nationality, identity_card, language, disability, "
				+ "previous_salary, expected_salary "
				+ "FROM applicants WHERE applicant_email = '" + applicantEmail + "'";
			BQuery rs = new BQuery(db, appSql);
			if (rs.moveNext()) {
				data.title = rs.getString("person_title");
				data.surname = rs.getString("surname");
				data.othername = rs.getString("first_name");
				data.email = rs.getString("applicant_email");
				data.phone = rs.getString("applicant_phone");
				data.dob = rs.getString("date_of_birth");
				data.gender = rs.getString("gender");
				data.maritalStatus = rs.getString("marital_status");
				data.nationality = rs.getString("nationality");
				data.idNumber = rs.getString("identity_card");
				data.language = rs.getString("language");
				data.disability = rs.getString("disability");
				data.previousSalary = rs.getString("previous_salary");
				data.expectedSalary = rs.getString("expected_salary");
			}
			rs.close();
		}

		String addrSql = "SELECT sys_country_id, postal_code, post_office_box, town, street, premises FROM address "
			+ "WHERE (org_id = " + orgId + ") AND (table_id = " + userID + ") AND (table_name = 'entitys')";
		BQuery arq = new BQuery(db, addrSql);
		while (arq.moveNext()) {
			data.address.add(join(" - ", arq.getString("street"), arq.getString("town"),
				arq.getString("post_office_box"), arq.getString("postal_code")));
		}
		arq.close();

		String eduSql = "SELECT name_of_school, date_from, date_to, examination_taken, grades_obtained, details FROM education "
			+ "WHERE (org_id = " + orgId + ") AND (entity_id = " + userID + ")";
		BQuery edu = new BQuery(db, eduSql);
		while (edu.moveNext()) {
			data.education.add(join(" | ", edu.getString("name_of_school"),
				range(edu.getString("date_from"), edu.getString("date_to")),
				edu.getString("examination_taken"), edu.getString("grades_obtained")));
		}
		edu.close();

		String empSql = "SELECT date_from, date_to, employers_name, position_held, details FROM employment "
			+ "WHERE (org_id = " + orgId + ") AND (entity_id = " + userID + ")";
		BQuery emp = new BQuery(db, empSql);
		while (emp.moveNext()) {
			data.employment.add(join(" | ", emp.getString("employers_name"), emp.getString("position_held"),
				range(emp.getString("date_from"), emp.getString("date_to")), emp.getString("details")));
		}
		emp.close();

		String projSql = "SELECT cv_project_name, cv_project_date, details FROM cv_projects "
			+ "WHERE (org_id = " + orgId + ") AND (entity_id = " + userID + ")";
		BQuery proj = new BQuery(db, projSql);
		while (proj.moveNext()) {
			data.projects.add(join(" | ", proj.getString("cv_project_name"),
				proj.getString("cv_project_date"), proj.getString("details")));
		}
		proj.close();

		String skillSql = "SELECT state_skill, details FROM skills "
			+ "WHERE (org_id = " + orgId + ") AND (entity_id = " + userID + ")";
		BQuery sk = new BQuery(db, skillSql);
		while (sk.moveNext()) {
			data.skills.add(join(" - ", sk.getString("state_skill"), sk.getString("details")));
		}
		sk.close();

		String refSql = "SELECT address_name, company_name, position_held, phone_number, email FROM address "
			+ "WHERE (org_id = " + orgId + ") AND (table_id = " + userID + ") AND (table_name = 'referees')";
		BQuery ref = new BQuery(db, refSql);
		while (ref.moveNext()) {
			data.referees.add(join(" | ", ref.getString("address_name"), ref.getString("company_name"),
				ref.getString("position_held"), ref.getString("phone_number"), ref.getString("email")));
		}
		ref.close();

		return data;
	}

	private static String range(String from, String to) {
		from = from == null ? "" : from;
		to = to == null ? "" : to;
		if (from.isEmpty() && to.isEmpty()) return "";
		return from + " - " + to;
	}

	private static String join(String sep, String... parts) {
		List<String> vals = new ArrayList<>();
		for (String p : parts) {
			if (p != null && !p.trim().isEmpty()) vals.add(p.trim());
		}
		return String.join(sep, vals);
	}

	private static class ResumeData {
		String title, surname, othername, email, phone, dob, gender, maritalStatus,
			nationality, idNumber, language, disability, previousSalary, expectedSalary;
		List<String> address = new ArrayList<>();
		List<String> education = new ArrayList<>();
		List<String> employment = new ArrayList<>();
		List<String> projects = new ArrayList<>();
		List<String> skills = new ArrayList<>();
		List<String> referees = new ArrayList<>();
	}

	private static class PdfWriter {
		private final PDDocument doc;
		private final PDFont font =
				new PDType1Font(Standard14Fonts.FontName.HELVETICA);

		private final PDFont bold =
				new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
		private static final float MARGIN = 50;
		private static final float LEADING = 14;
		private PDPage page;
		private PDPageContentStream cs;
		private float y;

		PdfWriter(PDDocument doc) throws IOException {
			this.doc = doc;
			newPage();
		}

		private void newPage() throws IOException {
			page = new PDPage(PDRectangle.A4);
			doc.addPage(page);
			cs = new PDPageContentStream(doc, page);
			y = page.getMediaBox().getHeight() - MARGIN;
		}

		private void ensureRoom() throws IOException {
			if (y < MARGIN + LEADING) {
				cs.close();
				newPage();
			}
		}

		private void heading(String text) throws IOException {
    		text = sanitize(text);
			ensureRoom();
			cs.beginText();
			cs.setFont(bold, 13);
			cs.newLineAtOffset(MARGIN, y);
			cs.showText(text);
			cs.endText();
			y -= LEADING + 4;
		}

		private void line(String text) throws IOException {
			text = sanitize(text);
			if (text == null || text.isEmpty()) return;
			float maxWidth = page.getMediaBox().getWidth() - 2 * MARGIN;
			for (String wrapped : wrap(text, font, 11, maxWidth)) {
				ensureRoom();
				cs.beginText();
				cs.setFont(font, 11);
				cs.newLineAtOffset(MARGIN, y);
				cs.showText(wrapped);
				cs.endText();
				y -= LEADING;
			}
		}

		private void section(String title, List<String> items) throws IOException {
			if (items.isEmpty()) return;
			y -= 6;
			heading(title);
			for (String item : items) line("- " + item);
			y -= 6;
		}

		void writeResume(ResumeData d) throws IOException {
			String name = join(" ", nullToEmpty(d.title), nullToEmpty(d.othername), nullToEmpty(d.surname));
			heading(name.isEmpty() ? "Resume" : name);

			line(labeled("Email", d.email));
			line(labeled("Phone", d.phone));
			line(labeled("Date of Birth", d.dob));
			line(labeled("Gender", d.gender));
			line(labeled("Marital Status", d.maritalStatus));
			line(labeled("ID Number", d.idNumber));
			line(labeled("Nationality", d.nationality));
			line(labeled("Language", d.language));
			line(labeled("Previous Salary", d.previousSalary));
			line(labeled("Expected Salary", d.expectedSalary));
			line(labeled("Disability", d.disability));

			section("Address", d.address);
			section("Education", d.education);
			section("Experience", d.employment);
			section("Projects", d.projects);
			section("Skills", d.skills);
			section("Referees", d.referees);

			cs.close();
		}

		private static String labeled(String label, String value) {
			return (value == null || value.trim().isEmpty()) ? "" : label + ": " + value;
		}

		private static String sanitize(String s) {
			if (s == null || s.isEmpty()) return s;
			s = s.replace('\u2018', '\'').replace('\u2019', '\'')
				.replace('\u201C', '"').replace('\u201D', '"')
				.replace('\u2013', '-').replace('\u2014', '-')
				.replace('\u00A0', ' ');
			s = s.replaceAll("[\\u200B\\u200C\\u200D\\uFEFF]", "");
			StringBuilder sb = new StringBuilder(s.length());
			for (int i = 0; i < s.length(); i++) {
				char c = s.charAt(i);
				if (c == '\n' || c == '\t' || (c >= 0x20 && c <= 0x7E) || (c >= 0xA0 && c <= 0xFF)) {
					sb.append(c);
				}
			}
			return sb.toString();
		}

		private static String nullToEmpty(String s) {
			return s == null ? "" : s;
		}

		private static List<String> wrap(String text, PDFont font, float size, float maxWidth) throws IOException {
			List<String> lines = new ArrayList<>();
			StringBuilder current = new StringBuilder();
			for (String word : text.split(" ")) {
				String candidate = current.length() == 0 ? word : current + " " + word;
				if (font.getStringWidth(candidate) / 1000 * size > maxWidth && current.length() > 0) {
					lines.add(current.toString());
					current = new StringBuilder(word);
				} else {
					current = new StringBuilder(candidate);
				}
			}
			if (current.length() > 0) lines.add(current.toString());
			return lines;
		}
	}
}