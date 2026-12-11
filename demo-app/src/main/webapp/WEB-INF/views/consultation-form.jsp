<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.service.Html" %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Nouvelle consultation · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <a class="back" href="${pageContext.request.contextPath}/consultations">← Retour aux consultations</a>
        <p class="eyebrow">Parler à votre médecin</p>
        <h1>Nouvelle consultation</h1>
        <p class="muted intro">Décrivez votre demande. Votre médecin la retrouvera dans son espace et pourra vous répondre avec une ordonnance si nécessaire.</p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <form class="panel" method="post" action="${pageContext.request.contextPath}/consultations/new">
            <div class="form-grid">
                <label class="full">Motif de la consultation<input name="reason" maxlength="160" value="<%= Html.escape(request.getParameter("reason")) %>" placeholder="Ex. Douleurs et fatigue" required>
                </label>
                <label class="full">Symptômes et détails<textarea name="symptoms" maxlength="2000" placeholder="Depuis quand ? Que ressentez-vous ?" required><%= Html.escape(request.getParameter("symptoms")) %></textarea>
                </label>
            </div>
            <button class="primary">Envoyer la demande →</button>
        </form>
    </main>
</body>

</html>
