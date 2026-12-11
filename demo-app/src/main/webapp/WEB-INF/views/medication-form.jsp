<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.model.Medication,mg.eddy.demo.service.Html" %>
<% Medication medication = (Medication)request.getAttribute("medication"); boolean editing = request.getParameter("id") != null; if (editing && medication == null) response.setStatus(404); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Médicament · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=3">
</head>

<body>
    <%@ include file="nav.jspf" %>
    <main class="container narrow">
        <a class="back" href="${pageContext.request.contextPath}/medicaments">← Retour aux médicaments</a>
        <% if (editing && medication == null) { %>
        <h1>Médicament introuvable</h1>
        <% } else { %>
        <p class="eyebrow">Catalogue médical</p>
        <h1>
            <%= editing ? "Modifier le médicament" : "Ajouter un médicament" %>
        </h1>
        <p class="muted">Les changements du catalogue ne modifient pas les ordonnances déjà envoyées.</p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <form class="panel" method="post" action="${pageContext.request.contextPath}/medicaments/<%= editing ? "edit" : "new" %>">
            <% if (editing) { %>
            <input type="hidden" name="id" value="<%= Html.escape(medication.getId()) %>">
            <% } %>
            <div class="form-grid">
                <label class="full">Nom du médicament<input name="name" maxlength="120" value="<%= Html.escape(editing ? medication.getName() : request.getParameter("name")) %>" required>
                </label>
                <label>Forme<input name="form" maxlength="80" placeholder="Comprimé, sirop..." value="<%= Html.escape(editing ? medication.getForm() : request.getParameter("form")) %>" required>
                </label>
                <label>Dosage / concentration<input name="strength" maxlength="80" placeholder="Ex. 500 mg" value="<%= Html.escape(editing ? medication.getStrength() : request.getParameter("strength")) %>" required>
                </label>
                <% if (editing) { %>
                <label class="check-label full">
                    <input type="checkbox" name="active" <%= medication.isActive() ? "checked" : "" %>> Disponible pour les nouvelles ordonnances</label>
                <% } %>
            </div>
            <button class="primary">Enregistrer →</button>
        </form>
        <% } %>
    </main>
</body>

</html>