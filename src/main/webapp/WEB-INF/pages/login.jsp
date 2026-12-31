<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Sign in">
    <div class="door">
        <section class="intro">
            <h1>${f:t('The whole day of a medical center on one board')}</h1>
            <p>${f:t('Patients book, doctors see their day, and reception plans the operating rooms. Each of them sees the change at once, here and in the Android app.')}</p>
            <svg class="art" viewBox="0 0 576 150" aria-hidden="true">
                <g class="art-lines"><path d="M96 14v136M192 14v136M288 14v136M384 14v136M480 14v136"/></g>
                <g class="tone-2"><rect x="0" y="22" width="188" height="34" rx="8"/><rect x="292" y="22" width="92" height="34" rx="8"/></g>
                <g class="tone-6"><rect x="100" y="64" width="236" height="34" rx="8"/></g>
                <g class="tone-1"><rect x="4" y="106" width="92" height="34" rx="8"/><rect x="392" y="64" width="140" height="34" rx="8"/></g>
                <g class="tone-3"><rect x="196" y="106" width="140" height="34" rx="8"/></g>
                <g class="tone-4"><rect x="440" y="106" width="96" height="34" rx="8"/></g>
                <path class="art-now" d="M364 6v144"/>
            </svg>
            <c:if test="${demo}">
                <h2>${f:t('Look around as')}</h2>
                <div class="demo-doors">
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-patient"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>${f:t('Patient')}</strong> ${f:t('book, see your place in line and your bills')}</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-doctor"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>${f:t('Doctor')}</strong> ${f:t('your visits, prescriptions and operations')}</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-reception"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>${f:t('Reception')}</strong> ${f:t('arrivals, operating rooms and payments')}</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-admin"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>${f:t('Admin')}</strong> ${f:t('everything with the reports, view only')}</button></form>
                </div>
            </c:if>
        </section>
        <section class="enter">
            <h2>${f:t('Sign in')}</h2>
            <form method="post" action="login" class="stack" id="loginForm">
                <m:field name="username" label="Username" required="true" autocomplete="username" max="40"/>
                <m:field name="password" label="Password" type="password" required="true" autocomplete="current-password" max="100"/>
                <button>${f:t('Sign in')}</button>
            </form>
            <p>${f:t('New patient?')}&#32;<a href="signup">${f:t('Create an account')}</a></p>
        </section>
    </div>
</m:page>
