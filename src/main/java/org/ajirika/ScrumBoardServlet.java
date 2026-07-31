package org.ajirika;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.baraza.DB.BDB;
import org.json.JSONArray;
import org.json.JSONObject;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/scrumboard")
public class ScrumBoardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        handleRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        handleRequest(request, response);
    }

    private void handleRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. Check authentication
        if (request.getUserPrincipal() == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "User not authenticated");
            return;
        }

        String username = request.getUserPrincipal().getName();

        BDB dbConn = new BDB("java:/comp/env/jdbc/database");
        Connection conn = dbConn.getDB();

        int entityId = -1;
        int orgId = 0;

        try {
            String userSql = "SELECT entity_id, org_id FROM entitys WHERE user_name = ?";
            try (PreparedStatement stmt = conn.prepareStatement(userSql)) {
                stmt.setString(1, username);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        entityId = rs.getInt("entity_id");
                        orgId = rs.getInt("org_id");
                    }
                }
            }

            if (entityId == -1) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "User profile not found");
                return;
            }

            String action = request.getParameter("action");
            if (action == null) {
                action = "list";
            }

            JSONObject jsonResponse = new JSONObject();

            if ("list".equals(action)) {
                JSONArray cards = new JSONArray();
                String listSql = "SELECT card_id, category, title, description, priority, assignee, color_label, sort_order, created_at "
                        +
                        "FROM scrum_cards WHERE entity_id = ? AND org_id = ? ORDER BY sort_order ASC, created_at DESC";
                try (PreparedStatement stmt = conn.prepareStatement(listSql)) {
                    stmt.setInt(1, entityId);
                    stmt.setInt(2, orgId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            JSONObject card = new JSONObject();
                            card.put("card_id", rs.getInt("card_id"));
                            card.put("category", rs.getString("category"));
                            card.put("title", rs.getString("title"));
                            card.put("description", rs.getString("description"));
                            card.put("priority", rs.getString("priority"));
                            card.put("assignee", rs.getString("assignee"));
                            card.put("color_label", rs.getString("color_label"));
                            card.put("sort_order", rs.getInt("sort_order"));
                            card.put("created_at",
                                    rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toString()
                                            : "");
                            cards.put(card);
                        }
                    }
                }
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().print(cards.toString());
                return;

            } else if ("create".equals(action)) {
                String category = request.getParameter("category");
                String title = request.getParameter("title");
                String description = request.getParameter("description");
                String priority = request.getParameter("priority");
                String assignee = request.getParameter("assignee");
                String colorLabel = request.getParameter("color_label");
                String sortOrderStr = request.getParameter("sort_order");
                int sortOrder = 0;
                if (sortOrderStr != null && !sortOrderStr.isEmpty()) {
                    try {
                        sortOrder = Integer.parseInt(sortOrderStr);
                    } catch (NumberFormatException e) {

                    }
                }

                if (title == null || title.trim().isEmpty() || category == null || category.trim().isEmpty()) {
                    jsonResponse.put("success", false);
                    jsonResponse.put("message", "Title and category are required");
                } else {
                    String insertSql = "INSERT INTO scrum_cards (org_id, entity_id, category, title, description, priority, assignee, color_label, sort_order) "
                            +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    int generatedId = -1;
                    try (PreparedStatement stmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                        stmt.setInt(1, orgId);
                        stmt.setInt(2, entityId);
                        stmt.setString(3, category.trim());
                        stmt.setString(4, title.trim());
                        stmt.setString(5, description != null ? description.trim() : null);
                        stmt.setString(6, priority != null ? priority.trim() : "Medium");
                        stmt.setString(7, assignee != null ? assignee.trim() : null);
                        stmt.setString(8, colorLabel != null ? colorLabel.trim() : "blue");
                        stmt.setInt(9, sortOrder);
                        stmt.executeUpdate();

                        try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                            if (generatedKeys.next()) {
                                generatedId = generatedKeys.getInt(1);
                            }
                        }
                    }
                    if (generatedId != -1) {
                        jsonResponse.put("success", true);
                        jsonResponse.put("card_id", generatedId);
                    } else {
                        jsonResponse.put("success", false);
                        jsonResponse.put("message", "Failed to retrieve generated card ID");
                    }
                }

            } else if ("update".equals(action)) {
                String cardIdStr = request.getParameter("card_id");
                String category = request.getParameter("category");
                String title = request.getParameter("title");
                String description = request.getParameter("description");
                String priority = request.getParameter("priority");
                String assignee = request.getParameter("assignee");
                String colorLabel = request.getParameter("color_label");
                String sortOrderStr = request.getParameter("sort_order");

                if (cardIdStr == null || cardIdStr.isEmpty() || title == null || title.trim().isEmpty()
                        || category == null || category.trim().isEmpty()) {
                    jsonResponse.put("success", false);
                    jsonResponse.put("message", "Card ID, title, and category are required");
                } else {
                    int cardId = Integer.parseInt(cardIdStr);
                    int sortOrder = 0;
                    if (sortOrderStr != null && !sortOrderStr.isEmpty()) {
                        try {
                            sortOrder = Integer.parseInt(sortOrderStr);
                        } catch (NumberFormatException e) {

                        }
                    }

                    String updateSql = "UPDATE scrum_cards SET category = ?, title = ?, description = ?, priority = ?, assignee = ?, color_label = ?, sort_order = ? "
                            +
                            "WHERE card_id = ? AND entity_id = ? AND org_id = ?";
                    int rowsUpdated = 0;
                    try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                        stmt.setString(1, category.trim());
                        stmt.setString(2, title.trim());
                        stmt.setString(3, description != null ? description.trim() : null);
                        stmt.setString(4, priority != null ? priority.trim() : "Medium");
                        stmt.setString(5, assignee != null ? assignee.trim() : null);
                        stmt.setString(6, colorLabel != null ? colorLabel.trim() : "blue");
                        stmt.setInt(7, sortOrder);
                        stmt.setInt(8, cardId);
                        stmt.setInt(9, entityId);
                        stmt.setInt(10, orgId);
                        rowsUpdated = stmt.executeUpdate();
                    }

                    if (rowsUpdated > 0) {
                        jsonResponse.put("success", true);
                    } else {
                        jsonResponse.put("success", false);
                        jsonResponse.put("message", "Card not found or access denied");
                    }
                }

            } else if ("updateCategory".equals(action)) {
                String cardIdStr = request.getParameter("card_id");
                String category = request.getParameter("category");

                if (cardIdStr == null || cardIdStr.isEmpty() || category == null || category.trim().isEmpty()) {
                    jsonResponse.put("success", false);
                    jsonResponse.put("message", "Card ID and category are required");
                } else {
                    int cardId = Integer.parseInt(cardIdStr);
                    String updateSql = "UPDATE scrum_cards SET category = ? WHERE card_id = ? AND entity_id = ? AND org_id = ?";
                    int rowsUpdated = 0;
                    try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                        stmt.setString(1, category.trim());
                        stmt.setInt(2, cardId);
                        stmt.setInt(3, entityId);
                        stmt.setInt(4, orgId);
                        rowsUpdated = stmt.executeUpdate();
                    }

                    if (rowsUpdated > 0) {
                        jsonResponse.put("success", true);
                    } else {
                        jsonResponse.put("success", false);
                        jsonResponse.put("message", "Card not found or access denied");
                    }
                }

            } else if ("delete".equals(action)) {
                String cardIdStr = request.getParameter("card_id");
                if (cardIdStr == null || cardIdStr.isEmpty()) {
                    jsonResponse.put("success", false);
                    jsonResponse.put("message", "Card ID is required");
                } else {
                    int cardId = Integer.parseInt(cardIdStr);
                    String deleteSql = "DELETE FROM scrum_cards WHERE card_id = ? AND entity_id = ? AND org_id = ?";
                    int rowsDeleted = 0;
                    try (PreparedStatement stmt = conn.prepareStatement(deleteSql)) {
                        stmt.setInt(1, cardId);
                        stmt.setInt(2, entityId);
                        stmt.setInt(3, orgId);
                        rowsDeleted = stmt.executeUpdate();
                    }

                    if (rowsDeleted > 0) {
                        jsonResponse.put("success", true);
                    } else {
                        jsonResponse.put("success", false);
                        jsonResponse.put("message", "Card not found or access denied");
                    }
                }
            } else {
                jsonResponse.put("success", false);
                jsonResponse.put("message", "Unknown action: " + action);
            }

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().print(jsonResponse.toString());

        } catch (SQLException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JSONObject err = new JSONObject();
            err.put("success", false);
            err.put("message", "Database error: " + e.getMessage());
            response.setContentType("application/json");
            response.getWriter().print(err.toString());
        } finally {
            dbConn.close();
        }
    }
}
