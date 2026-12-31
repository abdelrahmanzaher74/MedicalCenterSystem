<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Accounts" active="accounts">
    <div class="head"><h1>${f:t('Accounts of the team')}</h1></div>
    <details class="card" id="form"<c:if test="${not empty problem}"> open</c:if>>
        <summary>${f:t('Add an account')}</summary>
        <form method="post" action="accounts" class="fields">
            <input type="hidden" name="action" value="save">
            <m:field name="username" label="Username" required="true" max="40" autocomplete="off"/>
            <m:field name="password" label="Password" type="password" required="true" max="100" hint="At least 8 characters" autocomplete="new-password"/>
            <m:choice name="role" label="Role" required="true" options="RECEPTION:Reception,DOCTOR:Doctor,ADMIN:Admin"/>
            <m:choice name="doctorId" label="Which doctor (for a doctor account)" items="${doctors}" none="Not a doctor"/>
            <button>${f:t('Add account')}</button>
        </form>
    </details>
    <table class="list">
        <thead><tr><th>${f:t('Username')}</th><th>${f:t('Role')}</th><th>${f:t('Doctor')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
        <tbody>
        <c:forEach items="${accounts}" var="a">
            <tr>
                <td data-label="${f:t('Username')}"><c:out value="${a.username}"/></td>
                <td data-label="${f:t('Role')}">${f:t(fn:substring(a.role, 0, 1).concat(fn:toLowerCase(fn:substring(a.role, 1, 20))))}<c:if test="${a.demo}">&#32;<small>${f:t('demo')}</small></c:if></td>
                <td data-label="${f:t('Doctor')}"><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi></td>
                <td><c:if test="${a.username ne me.username and not a.demo}">
                    <form method="post" action="accounts" data-confirm="<c:out value="${f:t1('Delete the account {0}?', a.username)}"/>">
                        <input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${a.id}"><button class="quiet danger">${f:t('Delete')}</button>
                    </form></c:if></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    <c:if test="${demo}">
        <section>
            <h2>${f:t('Reset the demo')}</h2>
            <p>${f:t('Deletes everything visitors added, with the accounts they opened, and brings back the first demo data. Admin accounts stay.')}</p>
            <form method="post" action="accounts" data-confirm="${f:t('Delete everything visitors added and start the demo again?')}"><input type="hidden" name="action" value="reset"><button class="quiet danger">${f:t('Reset the demo')}</button></form>
        </section>
    </c:if>
</m:page>
