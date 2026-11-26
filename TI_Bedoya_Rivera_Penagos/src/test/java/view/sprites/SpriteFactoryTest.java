package view.sprites;

import exceptions.InvalidPositionException;
import model.CellType;
import model.CityMap;
import model.Position;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SpriteFactory and SpriteSheet: which sprite is created for each element and where its image is.
 * Methods under test: SpriteFactory.forCell / forMap / forOperator / forVehicle, SpriteSheet.resourcePath / exists
 */
class SpriteFactoryTest {

    private CityMap map;

    /** 2 rows x 3 columns with every kind of cell but MAIN_ROAD, plus one main road. */
    private void setupStage() {
        int[][] grid = {
                {0, 1, 2},
                {3, 4, 0}
        };
        map = new CityMap(grid);
    }

    @Test
    void forCell_eachCell_createsTileSpriteOfItsType() {
        // Arrange
        setupStage();

        // Act
        Sprite sprite = SpriteFactory.forCell(map, 1, 0);

        // Assert
        assertInstanceOf(TileSprite.class, sprite);
        assertEquals(CellType.OBSTACLE, ((TileSprite) sprite).getType());
        assertEquals("obstacle", sprite.getImageName());
    }

    @Test
    void forMap_wholeMap_createsOneSpritePerCellRowByRow() {
        // Arrange
        setupStage();

        // Act
        LinkedList<Sprite> tiles = SpriteFactory.forMap(map);

        // Assert
        assertEquals(6, tiles.size());
        assertEquals(new Position(0, 0), tiles.getFirst().getPosition());
        assertEquals("main_road", tiles.get(4).getImageName());
    }

    @Test
    void forCell_outsideTheMapOrWithoutMap_isRejected() {
        // Arrange
        setupStage();

        // Act + Assert
        assertThrows(InvalidPositionException.class, () -> SpriteFactory.forCell(map, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> SpriteFactory.forCell(null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> SpriteFactory.forVehicle(null));
    }

    @Test
    void forOperator_createsOperatorSprite() {
        // Act
        Sprite sprite = SpriteFactory.forOperator(new Position(0, 0), null);

        // Assert
        assertInstanceOf(OperatorSprite.class, sprite);
    }

    @Test
    void resourcePath_nameAndMissingImage_areHandled() {
        // Act + Assert
        assertEquals("/sprites/ambulance.png", SpriteSheet.resourcePath("ambulance"));
        assertFalse(SpriteSheet.exists("no_existe"));
        assertThrows(IllegalArgumentException.class, () -> SpriteSheet.resourcePath(" "));
    }
}
