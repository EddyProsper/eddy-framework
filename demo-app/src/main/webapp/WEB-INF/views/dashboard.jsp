<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,mg.eddy.demo.model.Patient,mg.eddy.demo.model.Consultation,mg.eddy.demo.service.Html" %>
<% List<Patient> patients = (List<Patient>)request.getAttribute("patients"); List<Consultation> consultations = (List<Consultation>)request.getAttribute("consultations"); int pending=0; for (Consultation c : consultations) if (c.isPending()) pending++; %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Tableau de bord · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container">
        <section class="hero">
            <p class="eyebrow">Espace médecin · votre cabinet</p>
            <h1>Bonjour, <%= Html.escape(current.getDisplayName()) %>
            </h1>
            <p class="muted">Les demandes de vos patients, les dossiers et les ordonnances réunis dans votre espace.</p>
            <div class="hero-actions">
                <a class="primary" href="${pageContext.request.contextPath}/consultations">Voir les consultations →</a>
                <a class="secondary" href="${pageContext.request.contextPath}/patients/new">+ Nouveau patient</a>
            </div>
        </section>
        <div class="summary">
            <div class="accent">
                <span>Consultations à traiter</span>
                <strong>
                    <%= pending %>
                </strong>
            </div>
            <div>
                <span>Patients suivis</span>
                <strong>
                    <%= patients.size() %>
                </strong>
            </div>
            <div>
                <span>Consultations au total</span>
                <strong>
                    <%= consultations.size() %>
                </strong>
            </div>
        </div>
        <div class="section-head">
            <div>
                <p class="eyebrow">À suivre</p>
                <h2>Demandes récentes</h2>
            </div>
            <a href="${pageContext.request.contextPath}/consultations">Tout voir →</a>
        </div>
        <% if (consultations.isEmpty()) { %>
        <div class="empty">Aucune consultation reçue. Les demandes des patients apparaîtront ici.</div>
        <% } else { %>
        <div class="grid-cards">
            <% for (int i=0;i<Math.min(4,consultations.size());i++) { Consultation c=consultations.get(i); %>
            <article class="card">
                <div class="card-meta">
                    <span class="badge <%= c.isPending() ? "" : "done" %>">
                        <%= c.isPending() ? "En attente" : "Terminée" %>
                    </span>
                    <span>
                        <%= Html.escape(c.getCreatedAt()) %>
                    </span>
                </div>
                <h3>
                    <%= Html.escape(c.getReason()) %>
                </h3>
                <p class="muted">
                    <%= Html.escape(c.getPatientName()) %>
                </p>
                <a class="card-link" href="${pageContext.request.contextPath}/consultations/view?id=<%= Html.escape(c.getId()) %>">Ouvrir →</a>
            </article>
            <% } %>
        </div>
        <% } %>
        <div class="section-head">
            <div>
                <p class="eyebrow">Votre patientèle</p>
                <h2>Patients</h2>
            </div>
            <a href="${pageContext.request.contextPath}/patients">Tous les patients →</a>
        </div>
        <% if (patients.isEmpty()) { %>
        <div class="empty">Aucun patient pour le moment. Créez votre premier dossier.</div>
        <% } else { %>
        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Patient</th>
                        <th>Date de naissance</th>
                        <th>Contact</th>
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