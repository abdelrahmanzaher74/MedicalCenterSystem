<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Equipment" active="equipment">
    <h1>Equipment</h1>
    <c:forEach items="${equipment}" var="e"><c:if test="${e.id eq editId}"><c:set var="editing" value="${e}"/></c:if></c:forEach>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${empty editing ? 'Add a device' : 'Change this device'}</summary>
        <form method="post" action="equipment" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:field name="name" label="Name" value="${editing.name}" required="true" max="80"/>
            <m:field name="model" label="Model" value="${editing.model}" required="true" max="20"/>
            <m:field name="price" label="Price (EGP)" type="number" value="${editing.price}" required="true"/>
            <m:field name="interval" label="Check every" value="${editing.interval}" required="true" max="15" hint="For example: 6 months"/>
            <button>Save device</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty equipment}"><p class="empty">No devices yet.</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>Name</th><th>Model</th><th>Price</th><th>Check every</th><th><span class="hidden">Actions</span></th></tr></thead>
                <tbody>
                <c:forEach items="${equipment}" var="e">
                    <tr>
                        <td data-label="Name"><c:out value="${e.name}"/></td>
                        <td data-label="Model"><c:out value="${e.model}"/></td>
                        <td data-label="Price">${f:money(e.price)}</td>
                        <td data-label="Check every"><c:out value="${e.interval}"/></td>
                        <td><m:rowActions page="equipment" id="${e.id}" what="${e.name} and its maintenance records"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
