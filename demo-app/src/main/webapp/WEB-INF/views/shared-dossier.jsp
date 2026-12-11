<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Patient,mg.eddy.demo.model.Consultation,mg.eddy.demo.model.Prescription,mg.eddy.demo.service.Html" %>
<% Patient patient = (Patient)request.getAttribute("patient"); List<Consultation> consultations = (List<Consultation>)request.getAttribute("consultations"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Dossier patient · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=6">
</head>

<body>
    <header class="shared-topbar">
        <a class="brand" href="${pageContext.request.contextPath}/">
            <span class="brand-icon">✳</span>
            <span>Eddy <em>Santé</em>
            </span>
        </a>
        <span class="small">Dossier consultable en lecture</span>
    </header>
    <main class="container narrow">
        <% if (patient == null) { response.setStatus(404); %>
        <p class="eyebrow">Lien introuvable</p>
        <h1>Dossier indisponible</h1>
        <p class="muted">Ce QR code ne correspond à aucun dossier patient.</p>
        <% } else { %>
        <p class="eyebrow">Fiche patient</p>
        <h1>
            <%= Html.escape(patient.getName()) %>
        </h1>
        <p class="muted">Informations du patient et historique des consultations.</p>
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
        <div class="section-head">
            <div>
                <p class="eyebrow">Suivi médical</p>
                <h2>Historique des consultations</h2>
            </div>
            <span class="small">
                <%= consultations.size() %> consultation(s)</span>
        </div>
        <% if (consultations.isEmpty()) { %>
        <div class="empty">Aucune consultation pour le moment.</div>
        <% } else { %>
        <% for (Consultation consultation : consultations) { %>
        <article class="panel shared-consultation">
            <div class="card-meta">
                <span class="badge <%= consultation.isPending() ? "" : "done" %>">
                    <%= consultation.isPending() ? "En attente" : "Réponse disponible" %>
                </span>
                <span>
                    <%= Html.escape(consultation.getCreatedAt()) %>
                </span>
            </div>
            <h3>
                <%= Html.escape(consultation.getReason()) %>
            </h3>
            <p class="eyebrow">Symptômes décrits</p>
            <p class="prose">
                <%= Html.escape(consultation.getSymptoms()) %>
            </p>
            <% if (!consultation.isPending()) { %>
            <div class="rule">
            </div>
            <p class="eyebrow">Réponse du médecin</p>
            <p class="prose">
                <%= Html.escape(consultation.getDiagnosis()) %>
            </p>
            <% if (!consultation.getPrescriptions().isEmpty()) { %>
            <h3>Ordonnance</h3>
            <% for (Prescription line : consultation.getPrescriptions()) { %>
            <div class="prescription">
                <strong>
                    <%= Html.escape(line.getMedicationName()) %>
                </strong>
                <p>
                    <%= Html.escape(line.getDosage()) %>
                </p>
            </div>
            <% } %>
            <% } %>
            <% } %>
        </article>
        <% } %>
        <% } %>
        <% } %>
    </main>
</body>

</html>