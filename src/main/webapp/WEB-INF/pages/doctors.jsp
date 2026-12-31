<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Doctors" active="doctors">
    <h1>Doctors</h1>
    <c:if test="${me.role eq 'ADMIN'}">
        <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
            <summary>${empty editing ? 'Add a doctor' : 'Change this doctor'}</summary>
            <form method="post" action="doctors" class="fields">
                <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
                <m:field name="name" label="Name" value="${editing.name}" required="true" max="60"/>
                <m:field name="ssn" label="SSN" value="${editing.ssn}" required="true" max="14" hint="9 to 14 digits"/>
                <m:field name="specialization" label="Specialization" value="${editing.specialization}" required="true" max="50"/>
                <m:choice name="departmentId" label="Department" value="${editing.department.id}" items="${departments}" required="true"/>
                <m:field name="price" label="Visit price (EGP)" type="number" value="${editing.price}" required="true"/>
                <m:choice name="gender" label="Gender" value="${editing.gender}" options="F:Female,M:Male"/>
                <m:field name="email" label="Email" type="email" value="${editing.email}" max="150"/>
                <m:field name="phone" label="Phone" value="${editing.phone}" max="15"/>
                <fieldset class="hours"><legend>Hours. Leave a day empty for a day off</legend>
                    <c:forEach items="${week}" var="day">
                        <c:set var="s" value="start${day.key}"/><c:set var="e" value="end${day.key}"/>
                        <div><span>${day.value}</span>
                            <input type="time" name="${s}" aria-label="${day.value} from" value="<c:out value="${not empty problem ? param[s] : hours[day.key].start}"/>"> to
                            <input type="time" name="${e}" aria-label="${day.value} to" value="<c:out value="${not empty problem ? param[e] : hours[day.key].end}"/>"></div>
                    </c:forEach>
                </fieldset>
                <button>Save doctor</button>
            </form>
        </details>
    </c:if>
    <table class="list">
        <thead><tr><th>Name</th><th>Specialization</th><th>Department</th><th>Phone</th><th>Visit price</th><c:if test="${me.role eq 'ADMIN'}"><th><span class="hidden">Actions</span></th></c:if></tr></thead>
        <tbody>
        <c:forEach items="${doctors}" var="d">
            <tr>
                <td data-label="Name"><bdi><c:out value="${d.name}"/></bdi></td>
                <td data-label="Specialization"><c:out value="${d.specialization}"/></td>
                <td data-label="Department"><c:out value="${d.department.name}"/></td>
                <td data-label="Phone"><c:out value="${d.phone}"/></td>
                <td data-label="Visit price">${f:money(d.price)}</td>
                <c:if test="${me.role eq 'ADMIN'}"><td><m:rowActions page="doctors" id="${d.id}" what="${d.name}"/></td></c:if>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</m:page>
