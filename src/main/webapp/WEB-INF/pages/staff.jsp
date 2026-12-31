<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Staff" active="staff">
    <div class="head"><h1>${f:t('Staff')}</h1></div>
    <c:forEach items="${staff}" var="s"><c:if test="${s.id eq editId}"><c:set var="editing" value="${s}"/></c:if></c:forEach>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${f:t(empty editing ? 'Add a staff member' : 'Change this staff member')}</summary>
        <form method="post" action="staff" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:field name="name" label="Name" value="${editing.name}" required="true" max="60"/>
            <m:field name="ssn" label="SSN" value="${editing.ssn}" required="true" max="14" hint="9 to 14 digits"/>
            <m:choice name="departmentId" label="Department" value="${editing.department.id}" items="${departments}" required="true"/>
            <m:field name="salary" label="Salary (EGP)" type="number" value="${editing.salary}"/>
            <m:field name="startDate" label="Start date" type="date" value="${editing.startDate}"/>
            <m:choice name="gender" label="Gender" value="${editing.gender}" options="F:Female,M:Male"/>
            <m:field name="email" label="Email" type="email" value="${editing.email}" max="150"/>
            <m:field name="phone" label="Phone" value="${editing.phone}" max="15"/>
            <button>${f:t('Save')}</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty staff}"><p class="empty">${f:t('No staff yet.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Name')}</th><th>${f:t('Department')}</th><th>${f:t('Phone')}</th><th>${f:t('Since')}</th><th>${f:t('Salary')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
                <tbody>
                <c:forEach items="${staff}" var="s">
                    <tr>
                        <td data-label="${f:t('Name')}"><bdi><c:out value="${s.name}"/></bdi></td>
                        <td data-label="${f:t('Department')}"><c:out value="${f:t(s.department.name)}"/></td>
                        <td data-label="${f:t('Phone')}"><c:out value="${s.phone}"/></td>
                        <td data-label="${f:t('Since')}">${f:day(s.startDate)}</td>
                        <td data-label="${f:t('Salary')}">${f:money(s.salary)}</td>
                        <td><m:rowActions page="staff" id="${s.id}" what="${s.name}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
