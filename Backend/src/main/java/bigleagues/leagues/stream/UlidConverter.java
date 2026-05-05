package bigleagues.leagues.stream;

import com.github.f4b6a3.ulid.Ulid;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class UlidConverter implements AttributeConverter<Ulid, String> {
  @Override
  public String convertToDatabaseColumn(Ulid attribute) {
    return (attribute == null) ? null : attribute.toString();
  }

  @Override
  public Ulid convertToEntityAttribute(String dbData) {
    return (dbData == null || dbData.trim().isEmpty()) ? null : Ulid.from(dbData);
  }
}
