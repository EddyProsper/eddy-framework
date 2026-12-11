<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Consultation,mg.eddy.demo.service.Html" %>
<% List<Consultation> consultations = (List<Consultation>)request.getAttribute("consultations"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Consultations · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">
                    <%= current.isDoctor() ? "Demandes reçues" : "Mon suivi" %>
                </p>
                <h1>Consultations</h1>
                <p class="muted">
                    <%= current.isDoctor() ? "Les demandes de vos patients et vos réponses au même endroit." : "Retrouvez vos demandes, réponses et ordonnances." %>
                </p>
            </div>
            <% if (!current.isDoctor()) { %>
            <a class="primary link-button" href="${pageContext.request.contextPath}/consultations/new">+ Nouvelle demande</a>
            <% } %>
        </div>
        <% if (consultations.isEmpty()) { %>
        <div class="empty">Aucune consultation pour le moment.</div>
        <% } else { %>
        <div class="grid-cards">
            <% for (Consultation c : consultations) { %>
            <article class="card">
                <div class="card-meta">
                    <span class="badge <%= c.isPending() ? "" : "done" %>">
                        <%= c.isPending() ? "En attente" : "Réponse disponible" %>
                    </span>
                    <span>
                        <%= Html.escape(c.getCreatedAt()) %>
                    </span>
                </div>
                <h3>
                    <%= Html.escape(c.getReason()) %>
                </h3>
                <p class="muted">
                    <%= current.isDoctor() ? Html.escape(c.getPatientName()) : Html.escape(c.getDoctorName()) %>
                </p>
                <a class="card-link" href="${pageContext.request.contextPath}/consultations/view?id=<%= Html.escape(c.getId()) %>">Ouvrir le dossier →</a>
            </article>
            <% } %>
        </div>
        <% } %>
    </main>
</body>

</html>