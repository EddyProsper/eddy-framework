<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Medication,mg.eddy.demo.service.Html" %>
<% List<Medication> medications = (List<Medication>)request.getAttribute("medications"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Médicaments · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">Catalogue médical</p>
                <h1>Médicaments</h1>
                <p class="muted">Préparez votre catalogue pour rédiger les ordonnances.</p>
            </div>
            <a class="primary link-button" href="${pageContext.request.contextPath}/medicaments/new">+ Ajouter un médicament</a>
        </div>
        <% if (medications.isEmpty()) { %>
        <div class="empty">Aucun médicament enregistré.</div>
        <% } else { %>
        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Nom</th>
                        <th>Forme</th>
                        <th>Dosage</th>
                        <th>État</th>
                        <th>
                        </th>
                    </tr>
                </thead>
                <tbody>
                    <% for (Medication m : medications) { %>
                    <tr>
                        <td>
                            <strong>
                                <%= Html.escape(m.getName()) %>
                            </strong>
                        </td>
                        <td>
                            <%= Html.escape(m.getForm()) %>
                        </td>
                        <td>
                            <%= Html.escape(m.getStrength()) %>
                        </td>
                        <td>
                            <span class="badge <%= m.isActive() ? "done" : "off" %>">
                                <%= m.isActive() ? "Actif" : "Archivé" %>
                            </span>
                        </td>
                        <td>
                            <a href="${pageContext.request.contextPath}/medicaments/edit?id=<%= Html.escape(m.getId()) %>">Modifier →</a>
                        </td>
                    </tr>
                    <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </main>
</body>

</html>