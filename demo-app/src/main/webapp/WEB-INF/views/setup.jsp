<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.service.Html" %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Première configuration · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body class="login-page">
    <main class="login-card">
        <div class="mark">✳</div>
        <p class="eyebrow">Première configuration</p>
        <h1>Créer le compte médecin</h1>
        <p class="muted">Ce compte administrera les dossiers patients. Cette étape n'apparaît qu'une seule fois et seulement depuis cet ordinateur.</p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <form method="post" action="${pageContext.request.contextPath}/setup">
            <label>Nom du médecin<input name="name" maxlength="120" required>
            </label>
            <label>Adresse e-mail<input type="email" name="email" maxlength="254" autocomplete="username" required>
            </label>
            <label>Spécialité<input name="specialty" maxlength="120" value="Médecine générale" required>
            </label>
            <label>Mot de passe<input type="password" name="password" autocomplete="new-password" required>
            </label>
            <button class="primary">Créer le compte</button>
        </form>
    </main>
</body>

</html>