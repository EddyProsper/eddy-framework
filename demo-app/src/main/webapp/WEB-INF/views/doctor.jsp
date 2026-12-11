<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.service.Html" %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Profil médecin · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <p class="eyebrow">Profil médecin</p>
        <h1>
            <%= Html.escape(current.getDisplayName()) %>
        </h1>
        <div class="panel">
            <div class="detail">
                <span>Identifiant unique</span>
                <strong class="mono">
                    <%= Html.escape(current.getProfileId()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Adresse e-mail</span>
                <strong>
                    <%= Html.escape(current.getEmail()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Spécialité</span>
                <strong>
                    <%= Html.escape(current.getSpecialty()) %>
                </strong>
            </div>
            <div class="detail">
                <span>Rôle</span>
                <strong>Médecin</strong>
            </div>
        </div>
    </main>
</body>

</html>