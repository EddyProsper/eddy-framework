<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="mg.eddy.demo.service.Html,mg.eddy.demo.repository.PatientRepository" %>
<% boolean demoAvailable = Boolean.TRUE.equals(request.getAttribute("demoAccountsReady")); %>
<!doctype html>
<html lang="fr">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Connexion · Eddy Santé</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/style.css?v=4">
</head>

<body class="login-page">
    <main class="login-card">
        <div class="mark">✳</div>
        <p class="eyebrow">Gestion des patients</p>
        <h1>Bienvenue sur Eddy Santé</h1>
        <p class="muted">Connectez-vous pour accéder à votre espace.</p>
        <% if (request.getAttribute("error") != null) { %>
        <p class="alert">
            <%= Html.escape(request.getAttribute("error")) %>
        </p>
        <% } %>
        <form method="post" action="${pageContext.request.contextPath}/login" id="login-form">
            <label>Adresse e-mail<input type="email" name="email" autocomplete="username" value="<%= Html.escape(request.getParameter("email")) %>" required>
            </label>
            <label>Mot de passe<input type="password" name="password" autocomplete="current-password" required>
            </label>
            <button class="primary">Se connecter</button>
        </form>
        <% if (demoAvailable) { %>
        <section class="demo-accounts" aria-label="Comptes de démonstration">
            <p class="eyebrow">Projet universitaire</p>
            <h2>Comptes de démonstration</h2>
            <div class="demo-account">
                <div>
                    <strong>Médecin</strong>
                    <code>
                        <%= PatientRepository.DEMO_DOCTOR_EMAIL %>
                    </code>
                    <span>Mot de passe : <b>
                            <%= PatientRepository.DEMO_DOCTOR_PASSWORD %>
                        </b>
                    </span>
                </div>
                <button type="button" class="demo-fill" data-email="<%= PatientRepository.DEMO_DOCTOR_EMAIL %>" data-password="<%= PatientRepository.DEMO_DOCTOR_PASSWORD %>">Utiliser</button>
            </div>
            <div class="demo-account">
                <div>
                    <strong>Patient</strong>
                    <code>
                        <%= PatientRepository.DEMO_PATIENT_EMAIL %>
                    </code>
                    <span>Mot de passe : <b>
                            <%= PatientRepository.DEMO_PATIENT_PASSWORD %>
                        </b>
                    </span>
                </div>
                <button type="button" class="demo-fill" data-email="<%= PatientRepository.DEMO_PATIENT_EMAIL %>" data-password="<%= PatientRepository.DEMO_PATIENT_PASSWORD %>">Utiliser</button>
            </div>
        </section>
        <script>
            document.querySelectorAll('.demo-fill').forEach(function(button) {
                button.addEventListener('click', function() {
                    var form = document.getElementById('login-form');
                    form.elements.email.value = button.dataset.email;
                    form.elements.password.value = button.dataset.password;
                    form.querySelector('.primary').focus();
                });
            });
        </script>
        <% } %>
    </main>
</body>

</html>