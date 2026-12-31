<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Maintenance" active="maintenance">
    <div class="head"><h1>${f:t('Maintenance')}</h1></div>
    <c:forEach items="${maintenance}" var="r"><c:if test="${r.id eq editId}"><c:set var="editing" value="${r}"/></c:if></c:forEach>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${f:t(empty editing ? 'Add a maintenance record' : 'Change this record')}</summary>
        <form method="post" action="maintenance" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:choice name="equipmentId" label="Device" value="${editing.equipment.id}" items="${equipment}" required="true"/>
            <m:field name="date" label="Date" type="date" value="${editing.date}" required="true"/>
            <m:field name="type" label="Type" value="${editing.type}" required="true" max="15" hint="For example: Routine"/>
            <m:field name="cost" label="Cost (EGP)" type="number" value="${editing.cost}" required="true"/>
            <m:choice name="companyId" label="Company" value="${editing.company.id}" items="${companies}" required="true"/>
            <m:choice name="status" label="Status" value="${editing.status}" options="Pending:Pending,Completed:Completed" required="true"/>
            <button>${f:t('Save record')}</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty maintenance}"><p class="empty">${f:t('No maintenance records yet.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Date')}</th><th>${f:t('Device')}</th><th>${f:t('Type')}</th><th>${f:t('Cost')}</th><th>${f:t('Company')}</th><th>${f:t('Status')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
                <tbody>
                <c:forEach items="${maintenance}" var="r">
                    <tr>
                        <td data-label="${f:t('Date')}">${f:day(r.date)}</td>
                        <td data-label="${f:t('Device')}"><c:out value="${f:t(r.equipment.name)}"/></td>
                        <td data-label="${f:t('Type')}"><c:out value="${f:t(r.type)}"/></td>
                        <td data-label="${f:t('Cost')}">${f:money(r.cost)}</td>
                        <td data-label="${f:t('Company')}"><c:out value="${f:t(r.company.name)}"/></td>
                        <td data-label="${f:t('Status')}"><span class="status ${r.status eq 'Completed' ? 'done' : 'booked'}"><c:out value="${f:t(r.status)}"/></span></td>
                        <td><m:rowActions page="maintenance" id="${r.id}" what="this record"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
