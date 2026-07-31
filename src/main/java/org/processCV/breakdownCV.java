package org.processCV;

import java.io.StringReader;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Properties;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.process.CoreLabelTokenFactory;
import edu.stanford.nlp.process.PTBTokenizer;

public class breakdownCV {
    private static final Logger log = Logger.getLogger(breakdownCV.class.getName());

    private static final Pattern EMAIL_PATTERN = Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b");
    private static final boolean DEBUG = false;
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:\\+?\\d{1,3}[-.\\s]?)?(?:\\d[-.\\s]?){8,12}\\d");
    private static final Pattern PERSONAL_INFO_PATTERN = Pattern.compile("(?im)^[ \\t]*(?:name|email|phone|address|contact|mobile)[ \\t]*:[ \\t]*([^\\n]+)");
    private static final Pattern DATE_RANGE_PATTERN2 = Pattern.compile(
        "(?i)(\\d{4}-\\d{2}-\\d{2}|(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s*\\d{0,4}|\\d{4}|present|currently)\\s*[-–—]\\s*(\\d{4}-\\d{2}-\\d{2}|(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s*\\d{0,4}|\\d{4}|present|currently)"
    );
    private static final Pattern DATE_RANGE_PATTERN3 = Pattern.compile(
        "(?i)(?:from\\s+)?((jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+\\d{4}|\\d{4})\\s+to\\s+((jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+\\d{4}|\\d{4}|present|currently)"
    );
    private static final Pattern EMBEDDED_DATE_PATTERN = Pattern.compile(
        "(?i)(?:in|by|since|expected|finish|complete[sd]?)\\s+(?:in\\s+)?((jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+\\d{4})"
    );
    private static final String[] SUMMARY_HEADERS = {"summary", "profile", "professional summary", "personal profile", "about me", "objective"};
    private static final String[] EDUCATION_HEADERS = {"education", "educational background", "academic qualifications", "academic background", "qualifications"};
    private static final String[] EXPERIENCE_HEADERS = {
        "experience", "work experience", "employment history", "professional experience",
        "career history", "work history", "employment", "professional background",
        "practical experience", "practical cybersecurity experience", "practical experience & certifications"
    };
    private static final String[] SKILLS_HEADERS = {"skills", "technical skills", "core competencies", "key skills", "professional skills"};
    private static final String[] REFERENCES_HEADERS = {"references", "referees", "professional references"};
    private static final String[] PROJECTS_HEADERS = {"projects", "personal projects", "project"};
    private static final String[] CERTIFICATIONS_HEADERS = {
        "certifications", "certification", "licenses", "licenses & certifications",
        "certifications & licenses", "professional certifications"
    };

    private static final String[] DEGREE_TERMS = {"certificate", "bachelor", "master", "phd", "bsc", "msc", "diploma", "degree", "course", "high school"};
    private static final String[] SCHOOL_TERMS = {"school", "college", "university", "institute", "academy", "polytechnic", "secondary"};
    private static final String[] PROFESSIONAL_TITLES = {
        "engineer", "senior", "supervisor", "developer", "manager", "analyst", "consultant",
        "architect", "scientist", "designer", "specialist", "officer", "coordinator", "intern",
        "assistant", "technician", "executive", "director", "administrator", "trainer"
    };
    private static final String[] COMPANY_TERMS = {
        "company", "organization", "firm", "agency", "corporation", "bank", "enterprise",
        "association", "foundation", "startup", "ltd", "inc", "plc", "llc", "limited",
        "ventures", "solutions", "systems", "group", "labs", "partners", "technologies"
    };

    private static final String[] fullDateFormats = {
        "yyyy-MM-dd", "dd-MM-yyyy", "MM/dd/yyyy", "dd/MM/yyyy",
        "MMMM d, yyyy", "EEE, MMM d, yyyy", "yyyy/MM/dd"
    };
    private static final String[] partialDateFormats = {"MMMM yyyy", "MMM yyyy", "yyyy-MM"};

    // Bullet characters produced by PDF and DOCX parsers
    private static final String BULLET_REGEX = "^[\\s\\u2022\\u00b7\\u2013\\u200b\\ufffd\\u00c2\\u00b7•·–\\u25CF\\u25AA\\-]+";
    private static final Pattern BULLET_START = Pattern.compile("^[\\u2022\\u00b7\\u2013\\u25CF\\u25AA•·–\\-]\\s*");

    private boolean startsWithBullet(String raw) {
        return raw != null && BULLET_START.matcher(raw.trim()).find();
    }

    private List<CoreEntityMention> extractEntities(String cvText) {
        CoreDocument doc = new CoreDocument(cvText);
        nlpPipeline.annotate(doc);
        return doc.entityMentions();
    }

    private static final Set<String> NER_NOISE_TERMS = new HashSet<>(Arrays.asList(
        "analyzed", "applied", "performed", "wrote", "used", "currently", "from",
        "trained", "completed", "communicated", "answered", "researched",
        "developed", "designed", "conducted", "maintained", "virtual experience",
        "network reconnaissance", "soc analysis", "firewall configuration",
        "packet analysis", "iam simulation", "rbac", "candidate", "student",
        "host", "skilled"
    ));

    private boolean isNerNoise(String text) {
        if (text == null || text.trim().length() < 3) return true;
        String t = text.trim();
        if (BULLET_START.matcher(t).find()) return true;
        return NER_NOISE_TERMS.contains(t.toLowerCase());
    }

    private String findEntityInLine(String line, List<CoreEntityMention> entities, String... types) {
        if (entities == null || line == null) return null;
        String lowerLine = line.toLowerCase();
        for (CoreEntityMention em : entities) {
            for (String t : types) {
                if (t.equals(em.entityType()) && !isNerNoise(em.text())
                        && lowerLine.contains(em.text().toLowerCase())) {
                    return em.text();
                }
            }
        }
        return null;
    }

    private boolean looksLikeNewEntry(String raw, boolean prevWasBlank, boolean anyBulletsInSection) {
        if (startsWithBullet(raw)) return true;
        if (anyBulletsInSection) return false; 
        return prevWasBlank;
    }

    // Shared CoreNLP pipeline
    private static final StanfordCoreNLP nlpPipeline;

   static {
    Properties props = new Properties();
    props.setProperty("annotators", "tokenize,ssplit,pos,lemma,ner");
    props.setProperty("ner.model",
        "edu/stanford/nlp/models/ner/english.all.3class.distsim.crf.ser.gz," +
        "edu/stanford/nlp/models/ner/english.muc.7class.distsim.crf.ser.gz," +
        "edu/stanford/nlp/models/ner/english.conll.4class.distsim.crf.ser.gz," +
        "models/cv-ner-model.ser.gz");
    nlpPipeline = new StanfordCoreNLP(props);
}

    // Public Entry Points

    public JSONObject extractCVData(String cvText) {
        JSONObject result = new JSONObject();
        result.put("personal_info", new JSONObject());
        result.put("summary", "");
        result.put("education", new JSONArray());
        result.put("experience", new JSONArray());
        result.put("skills", new JSONArray());
        result.put("references", new JSONArray());
        result.put("projects", new JSONArray());
        result.put("certifications", new JSONArray());

        System.out.println("Plain text extracted: " + cvText.substring(0, Math.min(100, cvText.length())) + "...");

        if (DEBUG) debugExtraction(cvText);
        Map<String, List<String>> sections = extractSections(cvText);

        System.out.println("\n=== SECTIONS EXTRACTION RESULTS ===");
        for (Map.Entry<String, List<String>> entry : sections.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue().size() + " items");
            for (int i = 0; i < Math.min(3, entry.getValue().size()); i++)
                System.out.println("  - " + entry.getValue().get(i));
        }

        System.out.println("\n=== PERSONAL INFORMATION SECTION ===");
        extractPersonalInfo(cvText, result);
        System.out.println("Personal info extracted: " + result.getJSONObject("personal_info").toString(2));

        System.out.println("\n=== EDUCATION SECTION ===");
        result.put("education", parseEducation(sections.getOrDefault("education", Collections.emptyList())));

        System.out.println("\n=== NER PASS (full document) ===");
        List<CoreEntityMention> entities = extractEntities(cvText);
        System.out.println("Entities found: " + entities.size());

        System.out.println("\n=== EXPERIENCE SECTION ===");
        result.put("experience", parseExperience(sections.getOrDefault("experience", Collections.emptyList()), entities));

        System.out.println("\n=== SKILLS SECTION ===");
        result.put("skills", parseSkills(sections.getOrDefault("skills", Collections.emptyList())));

        System.out.println("\n=== REFERENCES SECTION ===");
        result.put("references", parseReferences(sections.getOrDefault("references", Collections.emptyList())));

        System.out.println("\n=== PROJECTS SECTION ===");
        result.put("projects", parseProjects(sections.getOrDefault("projects", Collections.emptyList())));

        System.out.println("\n=== CERTIFICATIONS SECTION ===");
        result.put("certifications", parseCertifications(sections.getOrDefault("certifications", Collections.emptyList())));

        result.put("cv_strength", cvStrength(result));

        System.out.println("\n=== CV EXTRACTION COMPLETED ===");
        System.out.println(result.toString());
        return result;
    }

    // Annotation tool entry point: reuses the existing static pipeline.
    public JSONArray tokenizeForAnnotation(String plainText) {
        JSONArray segments = new JSONArray();
        String[] lines = plainText.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.isEmpty()) continue;
            PTBTokenizer<CoreLabel> tokenizer = new PTBTokenizer<>(
                new StringReader(trimmed), new CoreLabelTokenFactory(), "");
            List<CoreLabel> tokenList = tokenizer.tokenize();
            JSONArray tokens = new JSONArray();
            for (CoreLabel tok : tokenList) tokens.put(tok.word());
            JSONObject segment = new JSONObject();
            segment.put("line", i);
            segment.put("tokens", tokens);
            segments.put(segment);
        }
        return segments;
    }

     // Called by analyzeHeaders — kept for API compatibility

    public JSONObject identifySections(Map<String, List<String>> allHeaders, String cvText) {
        JSONObject infoArray = new JSONObject();
        infoArray.put("education", new JSONArray());
        infoArray.put("experience", new JSONArray());
        infoArray.put("skills", new JSONArray());
        infoArray.put("references", new JSONArray());
        return infoArray;
    }

    // Section Extraction 

    private Map<String, List<String>> extractSections(String plainText) {
        Map<String, List<String>> sections = new HashMap<>();
        sections.put("summary", new ArrayList<>());
        sections.put("education", new ArrayList<>());
        sections.put("experience", new ArrayList<>());
        sections.put("skills", new ArrayList<>());
        sections.put("references", new ArrayList<>());
        sections.put("projects", new ArrayList<>());
        sections.put("certifications", new ArrayList<>());

        String[] lines = plainText.split("\\r?\\n");
        String currentSection = null;
        // Track how many non-header lines we've seen before first section
        // to avoid pre-header content leaking into inferred sections
        boolean firstSectionFound = false;

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("http") || trimmed.startsWith("mailto:")) continue;

            String detected = detectSectionHeader(trimmed);
            if (detected != null) {
                currentSection = detected;
                firstSectionFound = true;
                System.out.println("Set section: " + currentSection + " from line: " + trimmed);
                continue;
            }

            if (currentSection != null) {
                if (isStopHeader(trimmed)) { currentSection = null; continue; }
                boolean isReferences = "references".equals(currentSection);
                if (!isReferences && (EMAIL_PATTERN.matcher(trimmed).find()
                        || PHONE_PATTERN.matcher(trimmed).find()
                        || (trimmed.split(",").length == 2 && trimmed.length() < 30 && !containsAny(trimmed.toLowerCase(), DEGREE_TERMS)))) {
                    continue;
                }
                sections.get(currentSection).add(trimmed);
            }
            // Lines before first section header are intentionally ignored
            // to prevent summary/personal content leaking into sections
        }

        for (String s : sections.keySet())
            System.out.println("Section '" + s + "' contains " + sections.get(s).size() + " entries");

        return sections;
    }

    private String detectSectionHeader(String line) {
        // Strip leading section prefix: "A.", "B.", "1.", "II." etc.
        String stripped = line.replaceAll("(?i)^[a-z0-9]{1,3}\\.\\s*", "").trim();
        // Remove trailing punctuation/formatting
        stripped = stripped.replaceAll("[:\\-_=•]+$", "").trim();

        String lower = stripped.toLowerCase();

        // Must be short to be a header
        if (lower.length() > 65) return null;

        for (String h : SUMMARY_HEADERS)  if (lower.equals(h) || lower.startsWith(h)) return "summary";
        for (String h : EDUCATION_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return "education";
        for (String h : EXPERIENCE_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return "experience";
        for (String h : SKILLS_HEADERS)   if (lower.equals(h) || lower.startsWith(h)) return "skills";
        for (String h : REFERENCES_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return "references";
        for (String h : PROJECTS_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return "projects";
        for (String h : CERTIFICATIONS_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return "certifications";

        if (DEBUG) System.out.println("Checking header: '" + lower + "'");
        return null;
    }

    private static final String[] STOP_HEADERS = {"projects", "personal projects", "project", "accomplishments", "achievements", "awards"};

    private boolean isStopHeader(String line) {
        String lower = line.replaceAll("(?i)^[a-z0-9]{1,3}\\.\\s*", "").trim().toLowerCase();
        for (String h : STOP_HEADERS) if (lower.equals(h) || lower.startsWith(h)) return true;
        return false;
    }

    // Education 

    private JSONArray parseEducation(List<String> lines) {
        System.out.println("Parsing education with " + lines.size() + " lines");
        JSONArray result = new JSONArray();

        String institute = "", certificate = "", rawdate = "";

        for (String raw : lines) {
            String line = stripBullet(raw).trim();
            String lower = line.toLowerCase();
            System.out.println("  Edu line: " + line);

            if (line.isEmpty()) continue;

            // Date range detection - highest priority
            Matcher dm = DATE_RANGE_PATTERN2.matcher(lower);
            if (dm.find() && rawdate.isEmpty()) {
                rawdate = line;
                System.out.println("    -> date: " + rawdate);
                continue;
            }
            Matcher dm3 = DATE_RANGE_PATTERN3.matcher(lower);
            if (dm3.find() && rawdate.isEmpty()) {
                rawdate = dm3.group(1).trim() + " - " + dm3.group(3).trim();
                // If the portion before the date contains a degree term, also save as certificate
                String beforeDate = line.substring(0, dm3.start()).trim().replaceAll("[.,\\s]+$", "");
                if (certificate.isEmpty() && !beforeDate.isEmpty()
                        && containsAny(beforeDate.toLowerCase(), DEGREE_TERMS)) {
                    certificate = beforeDate;
                    System.out.println("    -> cert from to-range line: " + certificate);
                }
                System.out.println("    -> date (to-range): " + rawdate);
                continue;
            }

            // Degree/certificate detection
            // Handle combined lines like "UNIVERSITY NAME - Degree in X"
            if (containsAny(lower, DEGREE_TERMS)) {
                // If line also contains school term, split on " - " or ":"
                if (containsAny(lower, SCHOOL_TERMS)) {
                    String[] parts = line.split("\\s*[-–—:]\\s*", 2);
                    if (parts.length == 2) {
                        if (institute.isEmpty()) institute = parts[0].trim();
                        if (certificate.isEmpty()) certificate = parts[1].trim();
                        System.out.println("    -> combined: inst=" + institute + " cert=" + certificate);
                        continue;
                    }
                }
                if (certificate.isEmpty()) {
                    certificate = line;
                    // Extract an embedded single date from the same line
                    // e.g. "BSc Computer Science. Expected finish in November 2027."
                    if (rawdate.isEmpty()) {
                        Matcher dem = EMBEDDED_DATE_PATTERN.matcher(lower);
                        if (dem.find()) {
                            rawdate = " - " + dem.group(1).trim();
                            System.out.println("    -> date (embedded in cert): " + rawdate);
                        }
                    }
                    System.out.println("    -> certificate: " + certificate);
                    continue;
                }
            }

            // School/institution detection
            if (containsAny(lower, SCHOOL_TERMS) && institute.isEmpty()) {
                institute = line;
                System.out.println("    -> institute: " + institute);
                continue;
            }

            // If we have all three, save and reset
            if (!institute.isEmpty() && !certificate.isEmpty() && !rawdate.isEmpty()) {
                JSONObject newEntry = buildEducationEntry(institute, certificate, rawdate);
                boolean duplicate = false;
                for (int i = 0; i < result.length(); i++) {
                    if (result.getJSONObject(i).optString("institution","")
                            .contains(newEntry.optString("institution","").substring(0, 
                                Math.min(10, newEntry.optString("institution","").length())))) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) result.put(newEntry);

                System.out.println("    Saved education entry");
                institute = ""; certificate = ""; rawdate = "";
            }
        }

        // Save last pending entry
        if (!institute.isEmpty() || !certificate.isEmpty()) {
            if (!rawdate.isEmpty() || !certificate.isEmpty()) {
                result.put(buildEducationEntry(
                    institute.isEmpty() ? "Unknown" : institute,
                    certificate.isEmpty() ? "Unknown" : certificate,
                    rawdate
                ));
            }
        }

        // If two institutions share the same 10-char prefix keep only the longer (more complete) one
        JSONArray deduped = new JSONArray();
        for (int i = 0; i < result.length(); i++) {
            String inst = result.getJSONObject(i).optString("institution", "");
            String prefix = inst.substring(0, Math.min(10, inst.length()));
            boolean superseded = false;
            for (int j = 0; j < result.length(); j++) {
                if (i == j) continue;
                String other = result.getJSONObject(j).optString("institution", "");
                if (other.startsWith(prefix) && other.length() > inst.length()) {
                    superseded = true; break;
                }
            }
            if (!superseded) deduped.put(result.getJSONObject(i));
        }
        System.out.println("Education entries parsed: " + deduped.length());
        return deduped;
    }

    private JSONObject buildEducationEntry(String institute, String certificate, String rawdate) {
        JSONObject entry = new JSONObject();
        String[] parts = rawdate.replaceAll("[–—]", "-").split("\\s*-\\s*", 2);
        String eduFrom = parts.length >= 1 ? parseDateFlexible(parts[0].trim()) : "";
        String eduTo   = parts.length == 2 ? parseDateFlexible(parts[1].trim()) : "";

        String certLower = certificate.toLowerCase();
        String eduLevel;
        if (certLower.contains("certificate"))                                  eduLevel = "4";
        else if (certLower.contains("high school"))                             eduLevel = "3";
        else if (certLower.contains("secondary"))                               eduLevel = "2";
        else if (certLower.contains("bachelor") || certLower.contains("bsc") || certLower.contains("degree")) eduLevel = "8";
        else if (certLower.contains("master") || certLower.contains("phd"))    eduLevel = "9";
        else if (certLower.contains("diploma"))                                 eduLevel = "7";
        else                                                                    eduLevel = "N/A";

        entry.put("edu-level", eduLevel);
        entry.put("institution", institute);
        entry.put("edu-from", eduFrom);
        entry.put("edu-to", eduTo);
        entry.put("certification", certificate);
        return entry;
    }

    // Experience 

    private JSONArray parseExperience(List<String> lines, List<CoreEntityMention> entities) {
        System.out.println("Parsing experience with " + lines.size() + " lines");
        JSONArray result = new JSONArray();
        JSONObject current = null;

        boolean anyBullets = lines.stream().anyMatch(this::startsWithBullet);
        boolean prevWasBlank = false;

        for (String raw : lines) {
            boolean thisWasBlank = raw == null || raw.trim().isEmpty();
            String line = stripBullet(raw).trim();
            if (line.isEmpty()) { prevWasBlank = true; continue; }
            System.out.println("  Exp line: " + line);

            boolean newEntry = current == null
                || startsWithBullet(raw)
                || (!anyBullets && prevWasBlank);
            prevWasBlank = thisWasBlank;

            if (newEntry) {
                if (current != null) result.put(current);
                current = new JSONObject();

                String lower = line.toLowerCase();

                Matcher dm = DATE_RANGE_PATTERN2.matcher(lower);
                if (dm.find()) {
                    current.put("dates", dm.group(0));
                }

                if (containsAny(lower, PROFESSIONAL_TITLES)) {
                    String role = line.split("[:\\-–—]")[0].trim();
                    current.put("role", role);
                }

                Matcher employerM = Pattern.compile("\\bat\\s+([A-Z][\\w&.,'\\- ]{1,60})").matcher(line);
                if (employerM.find()) {
                    String employer = employerM.group(1).split("[\\(\\-–—]")[0].trim();
                    if (!employer.isEmpty()) {
                        current.put("employer", employer);
                    }
                }

                if (!current.has("role")) {
                    String jt = findEntityInLine(line, entities, "JOB_TITLE", "TITLE");
                    if (jt != null) current.put("role", jt);
                }

                if (!current.has("employer")) {
                    String org = findEntityInLine(line, entities, "ORGANIZATION", "COMPANY");
                    if (org != null) current.put("employer", org);
                }

                current.put("description", line);
            } else {
                String prevDesc = current.optString("description", "");
                current.put("description", prevDesc.isEmpty() ? line : prevDesc + " " + line);
            }
        }
        if (current != null) result.put(current);

        System.out.println("Experience entries parsed: " + result.length());
        return result;
    }

    // Skills

    private JSONArray parseSkills(List<String> lines) {
    System.out.println("Parsing skills with " + lines.size() + " lines");
    JSONArray result = new JSONArray();

    // First pass: join continuation lines to their category header
    // A continuation line is one that has no colon and is not a new category
    List<String> joined = new ArrayList<>();
    String currentCategory = null;
    StringBuilder currentItems = new StringBuilder();

    for (String raw : lines) {
        String line = stripBullet(raw).trim();
        if (line.isEmpty()) continue;

        if (line.endsWith(":")) {
            // Pure category header with no items on same line
            if (currentCategory != null && currentItems.length() > 0) {
                joined.add(currentCategory + ": " + currentItems.toString().trim());
            }
            currentCategory = line.substring(0, line.length() - 1).trim();
            currentItems = new StringBuilder();
        } else if (line.contains(":") && !line.startsWith("http")) {
            // Category header with items on same line
            if (currentCategory != null && currentItems.length() > 0) {
                joined.add(currentCategory + ": " + currentItems.toString().trim());
            }
            int colon = line.indexOf(":");
            currentCategory = line.substring(0, colon).trim();
            currentItems = new StringBuilder(line.substring(colon + 1).trim());
        } else {
            if (currentCategory != null) {
                if (currentItems.length() > 0) currentItems.append(" ");
                currentItems.append(line);
            } else {
                joined.add(line);
            }
        }
    }
    // Flush last category
    if (currentCategory != null && currentItems.length() > 0) {
        joined.add(currentCategory + ": " + currentItems.toString().trim());
    }

    // Second pass: parse joined lines into skill objects
    for (String line : joined) {
        if (line.contains(":")) {
            int colon = line.indexOf(":");
            String category = line.substring(0, colon).trim();
            String items = line.substring(colon + 1).trim();
            for (String item : items.split(",")) {
                String s = item.trim();
                if (!s.isEmpty()) {
                    JSONObject obj = new JSONObject();
                    obj.put("category", category);
                    obj.put("skill", s);
                    result.put(obj);
                }
            }
        } else {
            String[] parts = line.split(",");
            for (String part : parts) {
                String s = part.trim();
                if (!s.isEmpty()) result.put(s);
            }
        }
    }

    System.out.println("Skills parsed: " + result.length());
    return result;
    }

    // References 

    private JSONArray parseReferences(List<String> lines) {
        System.out.println("Parsing references with " + lines.size() + " lines");
        JSONArray result = new JSONArray();
        JSONObject current = new JSONObject();

        for (String raw : lines) {
            String line = stripBullet(raw).trim();
            if (line.isEmpty()) {
                if (current.length() > 0) { result.put(current); current = new JSONObject(); }
                continue;
            }
            if (line.contains("@")) current.put("email", line);
            else if (PHONE_PATTERN.matcher(line).find()) current.put("phone", line);
            else if (!current.has("name")) current.put("name", line);
            else if (!current.has("organization")) current.put("organization", line);
            else if (!current.has("role")) current.put("role", line);
        }
        if (current.length() > 0) result.put(current);

        System.out.println("References parsed: " + result.length());
        return result;
    }

    // Projects

    private JSONArray parseProjects(List<String> lines) {
        System.out.println("Parsing projects with " + lines.size() + " lines");
        JSONArray result = new JSONArray();
        JSONObject current = null;

        boolean anyBullets = lines.stream().anyMatch(this::startsWithBullet);
        boolean prevWasBlank = false;

        for (String raw : lines) {
            boolean thisWasBlank = raw == null || raw.trim().isEmpty();
            String line = stripBullet(raw).trim();
            if (line.isEmpty()) { prevWasBlank = true; continue; }
            System.out.println("  Project line: " + line);

            boolean newEntry = current == null || looksLikeNewEntry(raw, prevWasBlank, anyBullets);
            prevWasBlank = thisWasBlank;

            if (newEntry) {
                if (current != null) result.put(current);
                current = new JSONObject();
                String[] parts = line.split("\\s*[-–—:]\\s*", 2);
                if (parts.length == 2 && !parts[0].isEmpty() && parts[0].length() < 80) {
                    current.put("name", parts[0].trim());
                    current.put("description", parts[1].trim());
                } else {
                    current.put("name", "");
                    current.put("description", line);
                }
            } else {
                String prevDesc = current.optString("description", "");
                current.put("description", prevDesc.isEmpty() ? line : prevDesc + " " + line);
            }
        }
        if (current != null) result.put(current);

        System.out.println("Project entries parsed: " + result.length());
        return result;
    }

    // Certifications

    private JSONArray parseCertifications(List<String> lines) {
        System.out.println("Parsing certifications with " + lines.size() + " lines");
        JSONArray result = new JSONArray();

        for (String raw : lines) {
            String line = stripBullet(raw).trim();
            if (line.isEmpty()) continue;
            System.out.println("  Certification line: " + line);
            result.put(line);
        }

        System.out.println("Certification entries parsed: " + result.length());
        return result;
    }

    // Personal Info

    private void extractPersonalInfo(String plainText, JSONObject result) {
        JSONObject personalInfo = new JSONObject();

        // Step 1: First non-empty, non-URL line = name
        for (String line : plainText.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("http") || trimmed.startsWith("mailto:")) continue;
            if (detectSectionHeader(trimmed) != null) continue;
            if (trimmed.length() > 2 && trimmed.length() < 60 && !trimmed.contains("@") && !trimmed.matches(".*\\d{5,}.*")) {
                String namePart = trimmed.split("[|,+]")[0].trim();
                if (namePart.length() > 2) {
                    personalInfo.put("name", namePart);
                    System.out.println("[FirstLine] Assigned name: " + namePart);
                }
            }
            break;
        }

        // Step 2: CoreNLP on first 1000 chars for email
        try {
            CoreDocument doc = new CoreDocument(plainText.substring(0, Math.min(1000, plainText.length())));
            nlpPipeline.annotate(doc);

            for (CoreEntityMention em : doc.entityMentions()) {
                System.out.println("  " + em.entityType() + ": " + em.text());
                if (em.entityType().equals("EMAIL") && !personalInfo.has("email")) {
                    personalInfo.put("email", em.text());
                }
                if (em.entityType().equals("PERSON") && !personalInfo.has("corenlp_name")) {
                    personalInfo.put("corenlp_name", em.text());
                    System.out.println("[CoreNLP custom] Assigned name: " + em.text());
                }
                if (em.entityType().equals("LOCATION") && !personalInfo.has("location")) {
                    personalInfo.put("location", em.text());
                }
                if (em.entityType().equals("COMPANY") && !personalInfo.has("current_company")) {
                    personalInfo.put("current_company", em.text());
                }
                if (em.entityType().equals("CERTIFICATION") && !personalInfo.has("certification")) {
                    personalInfo.put("certification", em.text());
                }
            }
                // Use CoreNLP name only if first-line heuristic produced something suspicious
                // (contains digits or is longer than 40 chars it is probably not a name)
                if (personalInfo.has("corenlp_name")) {
                    String firstLineName = personalInfo.optString("name", "");
                    if (firstLineName.isEmpty() || firstLineName.length() > 40 || firstLineName.matches(".*\\d.*")) {
                        personalInfo.put("name", personalInfo.getString("corenlp_name"));
                    }
                    personalInfo.remove("corenlp_name");
                }
        }
            catch (Exception e) {
                System.out.println("[CoreNLP] Failed: " + e.getMessage());
            }

        // Step 3: Regex fallbacks
        if (!personalInfo.has("email")) {
            Matcher m = EMAIL_PATTERN.matcher(plainText);
            if (m.find()) personalInfo.put("email", m.group(0));
        }
        // Step 4: Labeled fields 
        Matcher lm = PERSONAL_INFO_PATTERN.matcher(plainText);
        while (lm.find()) {
            String infoLine = lm.group(0).toLowerCase();
            String value = lm.group(1).trim();
            if (infoLine.contains("address") && !personalInfo.has("address")) personalInfo.put("address", value);
            else if (infoLine.contains("name") && !personalInfo.has("name")) personalInfo.put("name", value);
            else if ((infoLine.contains("phone") || infoLine.contains("mobile")) && !personalInfo.has("phone")) personalInfo.put("phone", value);
            else if (infoLine.contains("email") && !personalInfo.has("email")) personalInfo.put("email", value);
        }

        // Phone regex fallback (only if labeled-field scan didn't find phone)
        if (!personalInfo.has("phone")) {
            Matcher pm = PHONE_PATTERN.matcher(plainText.substring(0, Math.min(500, plainText.length())));
            if (pm.find()) personalInfo.put("phone", pm.group(0));
        }

        result.put("personal_info", personalInfo);
    }

    // CV Strength Scoring
    
    private static final double W_PERSONAL       = 15;
    private static final double W_ADDRESS        = 5;
    private static final double W_EDUCATION      = 15;
    private static final double W_EMPLOYMENT     = 20;
    private static final double W_SKILLS         = 15;
    private static final double W_PROJECTS       = 10;
    private static final double W_CERTIFICATIONS = 10;
    private static final double W_REFEREES       = 10;

    public JSONObject cvStrength(JSONObject cvData) {
        JSONObject categories = new JSONObject();
        JSONArray recommendations = new JSONArray();
        JSONArray observations = new JSONArray();
        double weightedTotal = 0;

        JSONObject personal = cvData.optJSONObject("personal_info");
        if (personal == null) personal = new JSONObject();

        // Personal details
        String[] personalFields = {"name", "email", "phone"};
        int personalPresent = 0;
        for (String f : personalFields) if (!personal.optString(f, "").trim().isEmpty()) personalPresent++;
        double personalScore = 100.0 * personalPresent / personalFields.length;
        categories.put("personal_details", round1(personalScore));
        weightedTotal += personalScore * W_PERSONAL / 100.0;
        if (!personal.has("email") || personal.optString("email", "").isEmpty())
            addRecommendation(recommendations, "PERSONAL DETAILS", "Add your email address so employers can reach you.", W_PERSONAL / personalFields.length);
        if (!personal.has("phone") || personal.optString("phone", "").isEmpty())
            addRecommendation(recommendations, "PERSONAL DETAILS", "Add your phone number so employers can reach you.", W_PERSONAL / personalFields.length);

        // Address
        boolean hasAddress = !personal.optString("address", "").trim().isEmpty();
        double addressScore = hasAddress ? 100 : 0;
        categories.put("address", round1(addressScore));
        weightedTotal += addressScore * W_ADDRESS / 100.0;
        if (!hasAddress)
            addRecommendation(recommendations, "ADDRESS", "Add the town and country you live in - employers filter candidates by location.", W_ADDRESS);

        // Education
        JSONArray education = cvData.optJSONArray("education");
        double educationScore = averageFieldCompleteness(education, new String[]{"institution", "certification", "edu-from"});
        categories.put("education", round1(educationScore));
        weightedTotal += educationScore * W_EDUCATION / 100.0;
        if (education == null || education.length() == 0)
            addRecommendation(recommendations, "EDUCATION", "Add your education history - it's one of the first things employers check.", W_EDUCATION);
        else if (educationScore < 100)
            addRecommendation(recommendations, "EDUCATION", "Fill in missing institution, qualification or date details on your education entries.", W_EDUCATION * (1 - educationScore / 100.0));

        // Employment history
        JSONArray experience = cvData.optJSONArray("experience");
        double employmentScore = scoreExperience(experience);
        categories.put("employment_history", round1(employmentScore));
        weightedTotal += employmentScore * W_EMPLOYMENT / 100.0;
        if (experience == null || experience.length() == 0)
            addRecommendation(recommendations, "EMPLOYMENT HISTORY", "Add your work experience - employers want to see your career history.", W_EMPLOYMENT);
        else if (employmentScore < 100)
            addRecommendation(recommendations, "EMPLOYMENT HISTORY", "Describe your duties and achievements in at least two lines per role - use numbers where you can.", W_EMPLOYMENT * (1 - employmentScore / 100.0));
        if (experience != null && experience.length() > 0 && !anyRoleMarkedCurrent(experience))
            observations.put("None of your roles is marked as current. Leave the end date blank on your present job.");

        // Skills
        JSONArray skills = cvData.optJSONArray("skills");
        int skillCount = skills == null ? 0 : skills.length();
        double skillsScore = tierScore(skillCount, new int[]{0, 1, 3, 6}, new double[]{0, 40, 75, 100});
        categories.put("skills", round1(skillsScore));
        weightedTotal += skillsScore * W_SKILLS / 100.0;
        if (skillCount < 3)
            addRecommendation(recommendations, "SKILLS", "List at least three skills - CVs with fewer are filtered out of most searches.", W_SKILLS * (75 - skillsScore) / 100.0);
        else if (skillCount < 6)
            addRecommendation(recommendations, "SKILLS", "Add more skills, including the tools and systems you use day to day.", W_SKILLS * (100 - skillsScore) / 100.0);
        if (skillCount > 0 && !allSkillsCategorized(skills))
            addRecommendation(recommendations, "SKILLS", "Group each skill under a category so employers know where it applies.", W_SKILLS * 0.15);

        // Projects
        JSONArray projects = cvData.optJSONArray("projects");
        int projectCount = projects == null ? 0 : projects.length();
        double projectsScore = tierScore(projectCount, new int[]{0, 1, 2, 3}, new double[]{0, 50, 80, 100});
        categories.put("projects", round1(projectsScore));
        weightedTotal += projectsScore * W_PROJECTS / 100.0;
        if (projectCount == 0)
            addRecommendation(recommendations, "PROJECTS", "Add a project or two - they show what you can actually build.", W_PROJECTS);
        else if (projectCount < 3)
            addRecommendation(recommendations, "PROJECTS", "Add another project to strengthen this section.", W_PROJECTS * (100 - projectsScore) / 100.0);

        // Certifications
        JSONArray certifications = cvData.optJSONArray("certifications");
        int certCount = certifications == null ? 0 : certifications.length();
        double certificationsScore = certCount > 0 ? 100 : 0;
        categories.put("certifications", round1(certificationsScore));
        weightedTotal += certificationsScore * W_CERTIFICATIONS / 100.0;
        if (certCount == 0)
            addRecommendation(recommendations, "CERTIFICATIONS", "Add any certifications or courses you've completed - they help prove your skills.", W_CERTIFICATIONS);

        // Referees
        JSONArray references = cvData.optJSONArray("references");
        double refereesScore = averageFieldCompleteness(references, new String[]{"name", "organization", "phone"});
        categories.put("referees", round1(refereesScore));
        weightedTotal += refereesScore * W_REFEREES / 100.0;
        if (references == null || references.length() == 0)
            addRecommendation(recommendations, "REFEREES", "Add at least one referee - employers often want someone to vouch for you.", W_REFEREES);
        else if (refereesScore < 100)
            addRecommendation(recommendations, "REFEREES", "Fill in complete contact details for each referee - name, organization and contact info.", W_REFEREES * (1 - refereesScore / 100.0));

        int overallScore = (int) Math.round(weightedTotal);
        String label = strengthLabel(overallScore);
        String summary = buildSummary(overallScore, label, recommendations);

        List<JSONObject> sortedRecs = new ArrayList<>();
        for (int i = 0; i < recommendations.length(); i++) sortedRecs.add(recommendations.getJSONObject(i));
        sortedRecs.sort((a, b) -> Double.compare(b.getDouble("impact"), a.getDouble("impact")));
        JSONArray finalRecs = new JSONArray();
        for (int i = 0; i < Math.min(6, sortedRecs.size()); i++) {
            JSONObject r = sortedRecs.get(i);
            r.put("impact", "+" + round1(r.getDouble("impact")) + "%");
            finalRecs.put(r);
        }

        JSONObject strength = new JSONObject();
        strength.put("score", overallScore);
        strength.put("label", label);
        strength.put("summary", summary);
        strength.put("categories", categories);
        strength.put("recommendations", finalRecs);
        strength.put("observations", observations);
        return strength;
    }

    private void addRecommendation(JSONArray recommendations, String category, String message, double impact) {
        if (impact <= 0) return;
        JSONObject rec = new JSONObject();
        rec.put("category", category);
        rec.put("message", message);
        rec.put("impact", impact);
        recommendations.put(rec);
    }

    private double averageFieldCompleteness(JSONArray entries, String[] fields) {
        if (entries == null || entries.length() == 0) return 0;
        double total = 0;
        for (int i = 0; i < entries.length(); i++) {
            Object item = entries.get(i);
            if (!(item instanceof JSONObject)) continue;
            JSONObject entry = (JSONObject) item;
            int present = 0;
            for (String f : fields) if (!entry.optString(f, "").trim().isEmpty()) present++;
            total += 100.0 * present / fields.length;
        }
        return total / entries.length();
    }

    private double scoreExperience(JSONArray experience) {
        if (experience == null || experience.length() == 0) return 0;
        double total = 0;
        for (int i = 0; i < experience.length(); i++) {
            JSONObject entry = experience.getJSONObject(i);
            double score = 0;
            if (!entry.optString("role", "").trim().isEmpty()) score += 100.0 / 3;
            if (!entry.optString("dates", "").trim().isEmpty()) score += 100.0 / 3;
            String description = entry.optString("description", "");
            if (description.trim().split("\\s+").length >= 15) score += 100.0 / 3;
            total += score;
        }
        return total / experience.length();
    }

    private boolean anyRoleMarkedCurrent(JSONArray experience) {
        for (int i = 0; i < experience.length(); i++) {
            String dates = experience.getJSONObject(i).optString("dates", "").toLowerCase();
            if (dates.contains("present") || dates.contains("current")) return true;
        }
        return false;
    }

    private boolean allSkillsCategorized(JSONArray skills) {
        for (int i = 0; i < skills.length(); i++) {
            Object s = skills.get(i);
            if (!(s instanceof JSONObject) || !((JSONObject) s).has("category")) return false;
        }
        return true;
    }

    private double tierScore(int count, int[] thresholds, double[] scores) {
        double result = scores[0];
        for (int i = 0; i < thresholds.length; i++) {
            if (count >= thresholds[i]) result = scores[i];
        }
        return result;
    }

    private String strengthLabel(int score) {
        if (score < 40) return "Poor";
        if (score < 60) return "Needs Improvement";
        if (score < 80) return "Fair";
        if (score < 95) return "Good";
        return "Excellent";
    }

    private String buildSummary(int score, String label, JSONArray recommendations) {
        StringBuilder sb = new StringBuilder();
        sb.append("Your CV strength is ").append(score).append("% (").append(label).append("). ");
        if (recommendations.length() > 0) {
            JSONObject top = recommendations.getJSONObject(0);
            for (int i = 1; i < recommendations.length(); i++) {
                if (recommendations.getJSONObject(i).getDouble("impact") > top.getDouble("impact")) top = recommendations.getJSONObject(i);
            }
            sb.append("The biggest single win: ").append(top.getString("message"));
        } else {
            sb.append("Your CV covers all the sections we can check.");
        }
        return sb.toString();
    }

    private double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    // Helpers 

    private String stripBullet(String line) {
        return line.replaceAll(BULLET_REGEX, "").trim();
    }

    private String parseDateFlexible(String dateStr) {
        DateTimeFormatter outputFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String trimmed = dateStr.trim().replaceAll("\\s+", " ");
        if (trimmed.equalsIgnoreCase("present") || trimmed.equalsIgnoreCase("ongoing") || trimmed.equalsIgnoreCase("current"))
            return LocalDate.now().format(outputFormat);
        for (String pattern : fullDateFormats) {
            try {
                return LocalDate.parse(trimmed, new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter()).format(outputFormat);
            } catch (DateTimeParseException ignored) {}
        }
        for (String pattern : partialDateFormats) {
            try {
                return YearMonth.parse(trimmed, new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter()).atDay(1).format(outputFormat);
            } catch (DateTimeParseException ignored) {}
        }
        try { return LocalDate.of(Integer.parseInt(trimmed), 1, 1).format(outputFormat); }
        catch (NumberFormatException ignored) {}
        System.out.println("Could not parse date: " + trimmed);
        return trimmed;
    }

    private boolean containsAny(String text, String[] keywords) {
        for (String k : keywords) if (text.contains(k)) return true;
        return false;
    }

    private void debugExtraction(String plainText) {
        if (!DEBUG) return;
        System.out.println("=== DEBUG: Content length: " + plainText.length());
        System.out.println("First 300 chars:\n" + plainText.substring(0, Math.min(300, plainText.length())));
        System.out.println("\n=== DEBUG: SECTION HEADER SCAN ===");
        String[] lines = plainText.split("\\r?\\n");
        for (int i = 0; i < Math.min(30, lines.length); i++) {
            String line = lines[i].trim();
            if (!line.isEmpty()) {
                String detected = detectSectionHeader(line);
                System.out.println("Line " + i + ": '" + line + "'" + (detected != null ? " -> SECTION: " + detected : ""));
            }
        }
    }
}