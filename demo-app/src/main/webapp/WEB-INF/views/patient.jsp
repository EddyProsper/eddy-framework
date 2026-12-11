<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Patient,mg.eddy.demo.model.Consultation,mg.eddy.demo.service.Html,mg.eddy.demo.service.DossierLink" %>
<% Patient patient = (Patient)request.getAttribute("patient"); List<Consultation> consultations = (List<Consultation>)request.getAttribute("consultations"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Profil patient · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=5">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <% if (current.isDoctor()) { %>
        <a class="back" href="${pageContext.request.contextPath}/patients">← Retour aux patients</a>
        <% } %>
        <% if (patient == null) { response.setStatus(404); %>
        <h1>Dossier introuvable</h1>
        <p class="muted">Ce dossier n’existe pas ou ne vous est pas attribué.</p>
        <% } else { %>
        <p class="eyebrow">
            <%= current.isDoctor() ? "Dossier patient" : "Mon espace santé" %>
        </p>
        <h1>
            <%= Html.escape(patient.getName()) %>
        </h1>
        <p class="muted">
            <%= current.isDoctor() ? "Profil et historique de consultation." : "Votre profil et vos échanges avec votre médecin." %>
        </p>
        <% if (!current.isDoctor()) { %>
        <a class="primary spacer" href="${pageContext.request.contextPath}/consultations/new">+ Demander une consultation</a>
        <% } %>
        <div class="panel">
            <div class="detail">
                <span>Identifiant unique</span>
                <strong class="mono">
                    <%= Html.escape(patient.getId()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Date de naissance</span>
                <strong>
                    <%= Html.escape(patient.getBirthDate()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Téléphone</span>
                <strong>
                    <%= Html.escape(patient.getPhone()) %>
                </strong>
            </div>
            <div class="detail">
                <span>E-mail</span>
                <strong>
                    <%= Html.escape(patient.getEmail()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Médecin référent</span>
                <strong>
                    <%= Html.escape(patient.getDoctorName()) %>
                </strong>
            </div>
        </div>
        <section class="qr-panel panel" aria-label="QR code du dossier patient">
            <div>
                <p class="eyebrow">Accès rapide au dossier</p>
                <h2>QR code patient</h2>
                <p class="muted">Scannez ce code pour ouvrir directement la fiche du patient et l’historique de ses consultations, sans connexion.</p>
                <a href="<%= Html.escape(DossierLink.forPatient(request, (String)request.getAttribute("qrToken"))) %>">Ouvrir le lien du dossier →</a>
                <p class="qr-address mono">
                    <%= Html.escape(DossierLink.forPatient(request, (String)request.getAttribute("qrToken"))) %>
                </p>
                <p class="small">Le téléphone doit être sur le même réseau Wi-Fi que ce PC. Le QR code donne un accès en lecture à la fiche et à l’historique : partagez-le uniquement avec la personne concernée.</p>
            </div>
            <img src="${pageContext.request.contextPath}/dossier/qr?id=<%= Html.escape(patient.getId()) %>" width="240" height="240" alt="QR code ouvrant le dossier de <%= Html.escape(patient.getName()) %>">
        </section>
        <div class="section-head">
            <div>
                <p class="eyebrow">Historique</p>
                <h2>Consultations</h2>
            </div>
            <a href="${pageContext.request.contextPath}/consultations">Tout voir →</a>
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
                </div>
                <h3>
                    <%= Html.escape(c.getReason()) %>
                </h3>
                <p class="muted">
                    <%= Html.escape(c.getCreatedAt()) %>
                </p>
                <a class="card-link" href="${pageContext.request.contextPath}/consultations/view?id=<%= Html.escape(c.getId()) %>">Voir la consultation →</a>
            </article>
            <% } %>
        </div>
        <% } %>
        <% } %>
    </main>
</body>

</html>