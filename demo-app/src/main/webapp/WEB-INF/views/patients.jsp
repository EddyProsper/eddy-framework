<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Patient,mg.eddy.demo.service.Html" %>
<% List<Patient> patients = (List<Patient>)request.getAttribute("patients"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Patients · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">Suivi médical</p>
                <h1>Patients</h1>
                <p class="muted">
                    <%= patients.size() %> dossier(s) associés à votre compte.</p>
            </div>
            <a class="primary link-button" href="${pageContext.request.contextPath}/patients/new">+ Nouveau patient</a>
        </div>
        <% if (patients.isEmpty()) { %>
        <div class="empty">Aucun patient enregistré.</div>
        <% } else { %>
        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Nom</th>
                        <th>ID unique</th>
                        <th>Naissance</th>
                        <th>E-mail</th>
                        <th>
                        </th>
                    </tr>
                </thead>
                <tbody>
                    <% for (Patient p : patients) { %>
                    <tr>
                        <td>
                            <strong>
                                <%= Html.escape(p.getName()) %>
                            </strong>
                        </td>
                        <td class="mono">
                            <%= Html.escape(p.getId()) %>
                        </td>
                        <td>
                            <%= Html.escape(p.getBirthDate()) %>
                        </td>
                        <td>
                            <%= Html.escape(p.getEmail()) %>
                        </td>
                        <td>
                            <a href="${pageContext.request.contextPath}/patients/view?id=<%= Html.escape(p.getId()) %>">Voir →</a>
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