<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Accounts" active="accounts">
    <h1>Accounts of the team</h1>
    <details class="card" id="form"<c:if test="${not empty problem}"> open</c:if>>
        <summary>Add an account</summary>
        <form method="post" action="accounts" class="fields">
            <input type="hidden" name="action" value="save">
            <m:field name="username" label="Username" required="true" max="40" autocomplete="off"/>
            <m:field name="password" label="Password" type="password" required="true" max="100" hint="At least 8 characters" autocomplete="new-password"/>
            <m:choice name="role" label="Role" required="true" options="RECEPTION:Reception,DOCTOR:Doctor,ADMIN:Admin"/>
            <m:choice name="doctorId" label="Which doctor (for a doctor account)" items="${doctors}" none="Not a doctor"/>
            <button>Add account</button>
        </form>
    </details>
    <table class="list">
        <thead><tr><th>Username</th><th>Role</th><th>Doctor</th><th><span class="hidden">Actions</span></th></tr></thead>
        <tbody>
        <c:forEach items="${accounts}" var="a">
            <tr>
                <td data-label="Username"><c:out value="${a.username}"/></td>
                <td data-label="Role">${fn:substring(a.role, 0, 1)}${fn:toLowerCase(fn:substring(a.role, 1, 20))}${a.demo ? ' (demo)' : ''}</td>
                <td data-label="Doctor"><bdi><c:out value="${a.doctor.name}"/></bdi></td>
                <td><c:if test="${a.username ne me.username and not a.demo}">
                    <form method="post" action="accounts" data-confirm="Delete the account <c:out value="${a.username}"/>?">
                        <input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${a.id}"><button class="quiet danger">Delete</button>
                    </form></c:if></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    <c:if test="${demo}">
        <section>
            <h2>Reset the demo</h2>
            <p>Deletes everything visitors added, with the accounts they opened, and brings back the first demo data. Admin accounts stay.</p>
            <form method="post" action="accounts" data-confirm="Delete everything visitors added and start the demo again?"><input type="hidden" name="action" value="reset"><button class="quiet danger">Reset the demo</button></form>
        </section>
    </c:if>
</m:page>
