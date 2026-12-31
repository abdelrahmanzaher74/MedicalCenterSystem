<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Equipment" active="equipment">
    <div class="head"><h1>${f:t('Equipment')}</h1></div>
    <c:forEach items="${equipment}" var="e"><c:if test="${e.id eq editId}"><c:set var="editing" value="${e}"/></c:if></c:forEach>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${f:t(empty editing ? 'Add a device' : 'Change this device')}</summary>
        <form method="post" action="equipment" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:field name="name" label="Name" value="${editing.name}" required="true" max="80"/>
            <m:field name="model" label="Model" value="${editing.model}" required="true" max="20"/>
            <m:field name="price" label="Price (EGP)" type="number" value="${editing.price}" required="true"/>
            <m:field name="interval" label="Check every" value="${editing.interval}" required="true" max="15" hint="For example: 6 months"/>
            <button>${f:t('Save device')}</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty equipment}"><p class="empty">${f:t('No devices yet.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Name')}</th><th>${f:t('Model')}</th><th>${f:t('Price')}</th><th>${f:t('Check every')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
                <tbody>
                <c:forEach items="${equipment}" var="e">
                    <tr>
                        <td data-label="${f:t('Name')}"><c:out value="${f:t(e.name)}"/></td>
                        <td data-label="${f:t('Model')}"><c:out value="${e.model}"/></td>
                        <td data-label="${f:t('Price')}">${f:money(e.price)}</td>
                        <td data-label="${f:t('Check every')}"><c:out value="${f:t(e.interval)}"/></td>
                        <td><m:rowActions page="equipment" id="${e.id}" what="${f:t1('{0} and its maintenance records', e.name)}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
