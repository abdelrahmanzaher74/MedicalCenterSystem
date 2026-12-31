<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Sign in">
    <div class="door">
        <section class="intro">
            <img src="assets/icon.svg" alt="" width="56" height="56">
            <h1>Medical Center</h1>
            <p>Appointments, patients and doctors in one place. Patients book from the site or the Android app, and the doctor and reception see it at once.</p>
            <c:if test="${demo}">
                <h2>Look around as</h2>
                <div class="demo-doors">
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-patient"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>Patient</strong> book and cancel visits</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-doctor"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>Doctor</strong> today's visits and patient files</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-reception"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>Reception</strong> patients and bookings</button></form>
                    <form method="post" action="login"><input type="hidden" name="username" value="demo-admin"><input type="hidden" name="password" value="Demo123"><button class="demo-door"><strong>Admin</strong> staff, equipment and reports, view only</button></form>
                </div>
            </c:if>
        </section>
        <section class="card">
            <h2>Sign in</h2>
            <form method="post" action="login" class="stack" id="loginForm">
                <m:field name="username" label="Username" required="true" autocomplete="username" max="40"/>
                <m:field name="password" label="Password" type="password" required="true" autocomplete="current-password" max="100"/>
                <button>Sign in</button>
            </form>
            <p>New patient? <a href="signup">Create an account</a></p>
        </section>
    </div>
</m:page>
