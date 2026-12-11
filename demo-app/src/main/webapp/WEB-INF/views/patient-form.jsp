<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.service.Html" %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Nouveau patient · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <a class="back" href="${pageContext.request.contextPath}/patients">← Retour aux patients</a>
        <p class="eyebrow">Nouveau dossier</p>
        <h1>Ajouter un patient</h1>
        <p class="muted">Un identifiant unique sera créé automatiquement. Les identifiants de connexion seront associés au profil patient.</p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <form class="panel" method="post" action="${pageContext.request.contextPath}/patients/new">
            <div class="form-grid">
                <label>Nom complet<input name="name" maxlength="120" required>
                </label>
                <label>Date de naissance<input type="date" name="birthDate" required>
                </label>
                <label>Téléphone<input type="tel" name="phone" maxlength="40" required>
                </label>
                <label>Adresse e-mail<input type="email" name="email" maxlength="254" required>
                </label>
                <label class="full">Mot de passe du patient<input type="password" name="password" autocomplete="new-password" required>
                </label>
            </div>
            <button class="primary">Créer le dossier</button>
        </form>
    </main>
</body>

</html>