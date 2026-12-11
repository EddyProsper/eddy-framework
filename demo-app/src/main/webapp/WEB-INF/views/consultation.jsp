<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Consultation,mg.eddy.demo.model.Medication,mg.eddy.demo.model.Prescription,mg.eddy.demo.service.Html" %>
<% Consultation consultation = (Consultation)request.getAttribute("consultation"); List<Medication> medications = (List<Medication>)request.getAttribute("medications"); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Suivi de consultation · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <a class="back" href="${pageContext.request.contextPath}/consultations">← Retour aux consultations</a>
        <% if (consultation == null) { response.setStatus(404); %>
        <h1>Consultation introuvable</h1>
        <p class="muted">Cette consultation ne vous est pas attribuée.</p>
        <% } else { %>
        <p class="eyebrow">Dossier de consultation</p>
        <h1>
            <%= Html.escape(consultation.getReason()) %>
        </h1>
        <p>
            <span class="badge <%= consultation.isPending() ? "" : "done" %>">
                <%= consultation.isPending() ? "En attente du médecin" : "Réponse disponible" %>
            </span>
        </p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <div class="panel">
            <div class="detail">
                <span>Patient</span>
                <strong>
                    <%= Html.escape(consultation.getPatientName()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Médecin</span>
                <strong>
                    <%= Html.escape(consultation.getDoctorName()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Demande envoyée</span>
                <strong>
                    <%= Html.escape(consultation.getCreatedAt()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Identifiant</span>
                <strong class="mono">
                    <%= Html.escape(consultation.getId()) %>
                </strong>
            </div>
        </div>
        <div class="panel">
            <p class="eyebrow">Ce que décrit le patient</p>
            <p class="prose">
                <%= Html.escape(consultation.getSymptoms()) %>
            </p>
        </div>
        <% if (!consultation.isPending()) { %>
        <div class="panel">
            <p class="eyebrow">Réponse du médecin</p>
            <p class="prose">
                <%= Html.escape(consultation.getDiagnosis()) %>
            </p>
            <% if (!consultation.getPrescriptions().isEmpty()) { %>
            <div class="rule">
            </div>
            <h2>Ordonnance</h2>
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
            <p class="small">Répondu le <%= Html.escape(consultation.getAnsweredAt()) %>
            </p>
        </div>
        <% } else if (current.isDoctor()) { %>
        <div class="panel">
            <p class="eyebrow">Répondre au patient</p>
            <h2>Compte rendu médical</h2>
            <% if (request.getAttribute("error") != null) { %>
            <p class="alert">
                <%= Html.escape(request.getAttribute("error")) %>
            </p>
            <% } %>
            <form method="post" action="${pageContext.request.contextPath}/consultations/answer">
                <input type="hidden" name="id" value="<%= Html.escape(consultation.getId()) %>">
                <label>Votre réponse<textarea name="diagnosis" maxlength="2000" placeholder="Votre évaluation et les conseils à suivre" required><%= Html.escape(request.getParameter("diagnosis")) %></textarea>
                </label>
                <div class="rule">
                </div>
                <h3>Ordonnance <span class="small">facultative, jusqu'à trois médicaments</span>
                </h3>
                <% if (medications.isEmpty()) { %>
                <p class="muted">Votre catalogue est vide. <a href="${pageContext.request.contextPath}/medicaments/new">Ajouter un médicament</a>.</p>
                <% } else { %>
                <% for (int i=0; i<3; i++) { %>
                <div class="med-row">
                    <label>Médicament <%= i+1 %>
                        <select name="medicationId">
                            <option value="">Aucun</option>
                            <% for (Medication m : medications) { %>
                            <option value="<%= Html.escape(m.getId()) %>">
                                <%= Html.escape(m.getName()) %> · <%= Html.escape(m.getForm()) %> · <%= Html.escape(m.getStrength()) %>
                            </option>
                            <% } %>
                        </select>
                    </label>
                    <label>Posologie<input name="dosage" maxlength="500" placeholder="Ex. 1 comprimé matin et soir">
                    </label>
                </div>
                <% } %>
                <% } %>
                <button class="primary spacer">Envoyer la réponse →</button>
            </form>
        </div>
        <% } else { %>
        <p class="notice spacer">Votre demande a été transmise. Vous verrez la réponse ici.</p>
        <% } %>
        <% } %>
    </main>
</body>

</html>
