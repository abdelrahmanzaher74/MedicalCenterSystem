<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Patients" active="patients">
    <h1>Patients</h1>
    <form method="get" action="patients" class="search">
        <label><span class="hidden">Search</span><input type="search" name="q" value="<c:out value="${param.q}"/>" placeholder="Name, phone or SSN" dir="auto"></label>
        <button class="quiet">Search</button>
    </form>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${empty editing ? 'Add a patient' : 'Change this patient'}</summary>
        <form method="post" action="patients" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:field name="name" label="Full name" value="${editing.name}" required="true" max="100"/>
            <m:field name="ssn" label="SSN" value="${editing.ssn}" max="14" hint="9 to 14 digits"/>
            <m:field name="phone" label="Phone" value="${editing.phone}" max="15"/>
            <m:field name="email" label="Email" type="email" value="${editing.email}" max="150"/>
            <m:choice name="gender" label="Gender" value="${editing.gender}" options="F:Female,M:Male"/>
            <m:field name="birthDate" label="Birth date" type="date" value="${editing.birthDate}"/>
            <m:choice name="maritalStatus" label="Marital status" value="${editing.maritalStatus}" options="Single:Single,Married:Married,Divorced:Divorced,Widowed:Widowed"/>
            <m:choice name="bloodTypeId" label="Blood type" value="${editing.bloodType.id}" items="${bloodTypes}" none="Not known"/>
            <m:field name="address" label="Address" value="${editing.address}" max="300"/>
            <button>Save patient</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty patients}"><p class="empty">No patient matches this search.</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>Name</th><th>Phone</th><th>SSN</th><th>Age</th><th>Blood</th><th><span class="hidden">Actions</span></th></tr></thead>
                <tbody>
                <c:forEach items="${patients}" var="p">
                    <tr>
                        <td data-label="Name"><a href="patient?id=${p.id}"><bdi><c:out value="${p.name}"/></bdi></a></td>
                        <td data-label="Phone"><c:out value="${p.phone}"/></td>
                        <td data-label="SSN"><c:out value="${p.ssn}" default="Not added"/></td>
                        <td data-label="Age">${f:age(p.birthDate)}</td>
                        <td data-label="Blood"><c:out value="${p.bloodType.name}"/></td>
                        <td><div class="row-actions"><a class="button" href="appointments?patientId=${p.id}#book">Book</a><m:rowActions page="patients" id="${p.id}" what="${p.name}"/></div></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <c:if test="${fn:length(patients) eq 50}"><p class="empty">Showing the first 50. Search to find others.</p></c:if>
        </c:otherwise>
    </c:choose>
</m:page>
